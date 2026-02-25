import subprocess
import time
import psutil
import re
import matplotlib.pyplot as plt
import os
import numpy as np
import glob
import sys
import pandas as pd
from datetime import datetime

# ======================= CONFIGURATION =======================

# 1. SET THE BASE DIRECTORY WHERE THE ALGORITHM FOLDERS ARE LOCATED.
base_jar_directory = "/home/user/Music/Compile-Test"

# 2. DEFINE THE ALGORITHMS YOU WANT TO COMPARE.
algorithms_to_test = {
    "HUIM-ACO-Neg-EUCS": {
        "path": "ACO_Modified/roaring.jar",
        "command_style": "direct",
        "run_in_folder": "ACO_Modified"
    },
    "HUIM-ACO-Neg": {
        "path": "rtwu/rtwu.jar",
        "command_style": "direct",
        "run_in_folder": "rtwu"
    },
    "HUIM-SetPSO-Neg": {
        "command_style": "class-path",
        "main_class": "ca.pfv.spmf.test.MainTestHUIM_SetPSO",
        "classpath": "bin",
        "run_in_folder": "spmf"
    },
    "HUIM-HC-Neg": {
        "command_style": "class-path",
        "main_class": "ca.pfv.spmf.test.MainTestHUIM_HC",
        "classpath": "bin",
        "run_in_folder": "spmf"
    },
    "HUIM-SA-Neg": {
        "command_style": "class-path",
        "main_class": "ca.pfv.spmf.test.MainTestHUIM_SA",
        "classpath": "bin",
        "run_in_folder": "spmf"
    },
    "HUIM-AF-Neg": {
        "command_style": "class-path",
        "main_class": "ca.pfv.spmf.algorithms.frequentpatterns.huimaf.MainTestHUIM_AF",
        "classpath": "bin",
        "run_in_folder": "spmf"
    }
}

# 3. DEFINE THE DATASETS TO TEST.
datasets_to_test = {
    "contextHUIM": {
        "path": "/home/user/Downloads/datasets/contextHUIM.txt",
        "utilities": [10, 20, 30, 40, 50]
    }
    #"mushroom_negative": {
    #    "path": "/home/user/Downloads/datasets/mushroom_negative.txt",
    #    "utilities": [110000, 100000, 90000, 80000, 70000, 60000, 50000]
    #},
    #"chess_negative": {
    #    "path": "/home/user/Downloads/datasets/chess_negative.txt",
    #    "utilities": [140000, 130000, 120000, 110000, 100000, 90000]
    #},
    #"retail_negative": {
    #    "path": "/home/user/Downloads/datasets/retail_negative.txt",
    #    "utilities": [2400, 2200, 2000, 1800, 1600, 1400, 1200, 1000]
    #}
}

# 4. NUMBER OF RUNS FOR EACH UTILITY VALUE.
runs_per_utility = 1

# 5. DEFINE THE MAIN DIRECTORY TO STORE ALL RESULTS.
main_results_dir = "benchmark_results_" + datetime.now().strftime("%Y-%m-%d_%H-%M-%S")

# =============================================================

def parse_output(output_text):
    """Parses stdout to extract performance metrics."""
    time_match = re.search(r"Total time ~ (\d+)", output_text)
    mem_match = re.search(r"Memory ~ ([\d.]+)", output_text)
    hui_match = re.search(r"High-utility itemsets count : (\d+)", output_text)
    
    time_ms = int(time_match.group(1)) if time_match else -1
    memory_mb = float(mem_match.group(1)) if mem_match else -1
    hui_count = int(hui_match.group(1)) if hui_match else -1
    
    return time_ms, memory_mb, hui_count

def run_benchmark_for_algorithm(algo_name, algo_details, dataset_name, dataset_info, results_base_path):
    """Runs the benchmark for one algorithm on one dataset and saves results."""
    
    input_file_path = dataset_info['path']
    utility_thresholds = dataset_info['utilities']
    
    run_directory = os.path.abspath(os.path.join(base_jar_directory, algo_details.get("run_in_folder", ".")))
    
    if "path" in algo_details:
        full_jar_path = os.path.abspath(os.path.join(base_jar_directory, algo_details.get("path")))
        if not os.path.exists(full_jar_path):
            print(f"--- SKIPPING '{algo_name}': JAR file not found at '{full_jar_path}' ---")
            return

    print(f"  Input file: {input_file_path}")

    for utility in utility_thresholds:
        utility_results_path = os.path.join(results_base_path, str(utility))
        os.makedirs(utility_results_path, exist_ok=True)
        
        print(f"--- Benchmarking '{algo_name}' for min_utility = {utility} ({runs_per_utility} runs) ---")
        
        run_data = []
        for i in range(runs_per_utility):
            print(f"  Run {i + 1}/{runs_per_utility}...", end=' ', flush=True)
            
            command_style = algo_details.get("command_style")
            
            if command_style == "spmf":
                jar_executable_path = os.path.relpath(full_jar_path, run_directory)
                output_file = os.path.join(utility_results_path, f"run_{i+1}_spmf_output.txt")
                command = ["java", "-jar", jar_executable_path, "run", algo_details['command_name'], input_file_path, output_file, str(utility)]
            
            elif command_style == "direct":
                jar_executable_path = os.path.relpath(full_jar_path, run_directory)
                command = ["java", "-jar", jar_executable_path, input_file_path, str(utility)]
            
            elif command_style == "class-path":
                output_file = os.path.join(utility_results_path, f"run_{i+1}_classpath_output.txt")
                command = ["java", "-cp", algo_details['classpath'], algo_details['main_class'], input_file_path, output_file, str(utility)]
            
            else:
                print(f"Unknown command_style for {algo_name}. Skipping.")
                continue

            print(f"\n    Executing in '{run_directory}': {' '.join(command)}")
            
            try:
                process = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, cwd=run_directory)
                p = psutil.Process(process.pid)
                peak_memory_mb = 0.0
                while process.poll() is None:
                    try:
                        current_memory_bytes = p.memory_info().rss
                        peak_memory_mb = max(peak_memory_mb, current_memory_bytes / (1024 * 1024))
                        time.sleep(0.05)
                    except psutil.NoSuchProcess:
                        break
                
                stdout, stderr = process.communicate()
                
                with open(os.path.join(utility_results_path, f"run_{i+1}_raw_output.log"), 'w') as f:
                    f.write(f"COMMAND: {' '.join(command)}\n\n--- STDOUT ---\n{stdout}\n\n--- STDERR ---\n{stderr}")

                if process.returncode != 0:
                    print(f"Failed with exit code {process.returncode}.")
                    continue

                time_ms, self_reported_mem, hui_count = parse_output(stdout)
                
                run_data.append({
                    "Run": i + 1, "Utility": utility, "Time_ms": time_ms,
                    "PeakMemory_MB_RSS": peak_memory_mb, "SelfReportedMemory_MB": self_reported_mem, "HUI_Count": hui_count
                })
                print(f"OK (Time: {time_ms}ms, Peak Mem: {peak_memory_mb:.2f}MB)")

            except Exception as e:
                print(f"An error occurred: {e}")
                if 'process' in locals() and process.poll() is None:
                    psutil.Process(process.pid).kill()

        if run_data:
            df = pd.DataFrame(run_data)
            df.to_csv(os.path.join(utility_results_path, "_summary.csv"), index=False)
            print(f"  Summary saved.\n")

def aggregate_and_plot_results(base_dir):
    """Reads all saved results, aggregates them, and generates comparison plots for each dataset."""
    print("\n" + "="*70 + "\n--- Aggregating and Plotting Final Results ---\n" + "="*70)
    
    dataset_dirs = [d for d in os.listdir(base_dir) if os.path.isdir(os.path.join(base_dir, d))]

    for dataset_name in dataset_dirs:
        print(f"\n--- Generating plot for dataset: {dataset_name} ---")
        dataset_path = os.path.join(base_dir, dataset_name)
        summary_files = glob.glob(os.path.join(dataset_path, "*", "*", "_summary.csv"))
        
        if not summary_files:
            print(f"No summary files found for dataset '{dataset_name}'. Skipping.")
            continue

        all_data = []
        for f in summary_files:
            parts = f.split(os.sep)
            algo_name, utility = parts[-3], int(parts[-2])
            df = pd.read_csv(f)
            all_data.append({
                "Algorithm": algo_name, "Utility": utility,
                "AvgTime_sec": df['Time_ms'].mean() / 1000.0,
                "AvgMemory_MB": df['PeakMemory_MB_RSS'].mean()
            })
        
        df_agg = pd.DataFrame(all_data)
        if df_agg.empty:
            print("No data aggregated. Cannot plot.")
            continue
            
        print("\nFinal Averaged Results:")
        print(df_agg.sort_values(by=["Algorithm", "Utility"]).to_string())

        # --- PLOTTING LOGIC ---
        fig, (ax1, ax2) = plt.subplots(2, 1, figsize=(12, 15))
        fig.suptitle(f'Algorithm Performance Comparison on "{dataset_name}" Dataset', fontsize=18)
        
        colors = ['#0072B2', '#E69F00', '#009E73', '#D55E00', '#56B4E9', '#CC79A7']     
        markers = ['^', 'o', 's', 'x', 'D', '*']
        hatches = ['/', '\\', 'xx', '..', '||', '++']
        linestyles = ['-', '--', '-.', ':', (0, (3, 5, 1, 5)), (0, (5, 1))]
        
        algorithms = df_agg['Algorithm'].unique()
        utilities_for_plot = sorted(df_agg['Utility'].unique())
        x_indices = np.arange(len(utilities_for_plot))
        bar_width = 0.8 / len(algorithms)

        for i, algo_name in enumerate(algorithms):
            subset = df_agg[df_agg['Algorithm'] == algo_name].sort_values(by='Utility')
            if len(subset) != len(utilities_for_plot): continue
            
            style_args = {'color': colors[i % len(colors)], 'marker': markers[i % len(markers)], 'label': algo_name}
            
            ax1.plot(subset['Utility'], subset['AvgTime_sec'], linestyle=linestyles[i % len(linestyles)], **style_args)
            
            bar_pos = x_indices - (bar_width * (len(algorithms) - 1) / 2) + i * bar_width
            
            # MODIFIED: Plot bars twice to have black borders and colored hatches
            # 1. Plot the colored hatch pattern with no border
            ax2.bar(bar_pos, subset['AvgMemory_MB'], bar_width, 
                    facecolor='none', 
                    hatch=hatches[i % len(hatches)], 
                    edgecolor=style_args['color'], 
                    linewidth=0,
                    label=algo_name)
            
            # 2. Plot the black border on top
            ax2.bar(bar_pos, subset['AvgMemory_MB'], bar_width,
                    facecolor='none',
                    edgecolor='black',
                    linewidth=1)

        # Formatting Axes
        ax1.set_ylabel('Avg. Time (seconds)', fontsize=12); ax1.set_title('Execution Time Comparison', fontsize=14)
        ax2.set_ylabel('Avg. Peak Memory (MB)', fontsize=12); ax2.set_title('Peak Memory Usage Comparison', fontsize=14)
        ax2.set_xlabel('Minimum Utility Threshold', fontsize=12)

        for ax in [ax1, ax2]:
            ax.grid(True, linestyle=':')
            for spine in ax.spines.values(): spine.set_visible(True)
        
        ax1.set_xticks(utilities_for_plot)
        ax1.set_xticklabels([f"{u:,}" for u in utilities_for_plot], rotation=45, ha="right")
        
        ax2.set_xticks(x_indices)
        ax2.set_xticklabels([f"{u:,}" for u in utilities_for_plot], rotation=45, ha="right")
        
        handles, labels = ax1.get_legend_handles_labels()
        fig.tight_layout(rect=[0, 0, 0.85, 0.95])
        fig.legend(handles, labels, loc='upper left', bbox_to_anchor=(0.85, 0.95))
        
        plot_filename = f'final_comparison_plot_{dataset_name}.png'
        plt.savefig(os.path.join(base_dir, plot_filename), dpi=300)
        print(f"\nGenerated comparative plot: {os.path.join(base_dir, plot_filename)}")
        plt.show()


# --- MAIN EXECUTION ---
if __name__ == "__main__":
    original_directory = os.getcwd()
    results_dir_abs_path = os.path.join(original_directory, main_results_dir)
    os.makedirs(results_dir_abs_path, exist_ok=True)
    print(f"Created main results directory: {results_dir_abs_path}")

    # --- Phase 1: Run Benchmarks ---
    for dataset_name, dataset_info in datasets_to_test.items():
        print("\n" + "#"*70)
        print(f"# BENCHMARKING DATASET: {dataset_name.upper()}")
        print("#"*70)
        
        for algo_name, algo_details in algorithms_to_test.items():
            algo_results_path = os.path.join(results_dir_abs_path, dataset_name, algo_name)
            os.makedirs(algo_results_path, exist_ok=True)
            print("\n" + "="*60 + f"\nProcessing Algorithm: {algo_name}\n" + "="*60)
            run_benchmark_for_algorithm(algo_name, algo_details, dataset_name, dataset_info, algo_results_path)
            
    # --- Phase 2: Aggregate and Plot Results ---
    aggregate_and_plot_results(results_dir_abs_path)
