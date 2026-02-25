import subprocess
import time
import psutil
import re
import matplotlib.pyplot as plt
import os
import platform
import numpy as np

# ======================= CONFIGURATION =======================

# 1. SET THE TWO KEY DIRECTORIES.
java_project_root = "/home/user/Downloads/spmf"
git_repo_directory = "/home/user/Downloads/spmf/src/ca/pfv/spmf/algorithms/frequentpatterns/HUIM_ACO"

# 2. SET THE INPUT DATASET TO USE FOR THE BENCHMARK.
# This path should be relative to the 'java_project_root' directory.
input_file_path = "/home/user/Downloads/datasets/mushroom.txt"


# 3. Define the Git commits you want to compare.
commits_to_test = {
    "RoaringBitmap": "c53a75cddacb48f4f2e44edb29ea7f33afa55cff",
   # "RTWU": "453a65b03be443e754ee53f571c9e146ba090489",
    "RSU + EUCS": "1cff3ead5cf719862f3cfc8428672c5b6f70846f"
}

# 4. Define the Java compilation command.
classpath_separator = ";" if platform.system() == "Windows" else ":"
java_compile_command = [
    "javac",
    "-encoding", "ISO-8859-1",
    "-cp", f"lib/RoaringBitmap-1.3.0.jar",
    "-d", "bin",
    "@sources.txt"
]


# 5. The base command to run your Java algorithm.
java_base_command = [
    "java",
    "-Xmx12g",
    "-cp",
    f"bin{classpath_separator}lib/RoaringBitmap-1.3.0.jar",
    "ca.pfv.spmf.algorithms.frequentpatterns.HUIM_ACO.MainTestHUIMACO"
]

# 6. The list of minimum utility thresholds you want to test.
utility_thresholds_to_test = [50000, 60000]
# Number of times to run the test for EACH utility value to get a stable average.
runs_per_utility = 3
# =============================================================

def run_benchmark_for_commit(commit_name):
    """Runs the full benchmark suite for a single commit."""
    commit_results = []
    for utility in utility_thresholds_to_test:
        print(f"--- Benchmarking '{commit_name}' for min_utility = {utility} ({runs_per_utility} runs) ---")
        
        # FIX: Construct the command correctly with separate arguments
        command = java_base_command + [input_file_path, str(utility)]
        
        # Optional: Uncomment the line below to see the exact command being run
        print(f"  Executing command: {' '.join(command)}")
        
        times_for_this_utility = []
        mems_for_this_utility = []
        huis_for_this_utility = []

        for i in range(runs_per_utility):
            print(f"  Run {i + 1}/{runs_per_utility}...", end=' ', flush=True)
            peak_memory_mb = 0.0
            
            try:
                process = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
                p = psutil.Process(process.pid)

                while process.poll() is None:
                    try:
                        current_memory_bytes = p.memory_info().rss
                        current_memory_mb = current_memory_bytes / (1024 * 1024)
                        if current_memory_mb > peak_memory_mb:
                            peak_memory_mb = current_memory_mb
                        time.sleep(0.05)
                    except psutil.NoSuchProcess:
                        break
                
                stdout, stderr = process.communicate()
                if process.returncode != 0:
                    # Print stderr from the Java process for better debugging
                    print(f"\nJava Error Output:\n{stderr}")
                    raise subprocess.CalledProcessError(process.returncode, command, stderr=stderr)

                time_match = re.search(r"Total time ~ (\d+)", stdout)
                hui_match = re.search(r"High-utility itemsets count : (\d+)", stdout)

                if time_match and hui_match:
                    time_ms = int(time_match.group(1))
                    hui_count = int(hui_match.group(1))
                    times_for_this_utility.append(time_ms / 1000.0)
                    mems_for_this_utility.append(peak_memory_mb)
                    huis_for_this_utility.append(hui_count)
                    print(f"Time: {time_ms / 1000.0:.2f}s, Peak Mem: {peak_memory_mb:.2f}MB, HUIs: {hui_count}")
                else:
                    print("Failed to parse output.")

            except Exception as e:
                print(f"An error occurred on run {i+1}: {e}")

        if times_for_this_utility:
            avg_time = sum(times_for_this_utility) / len(times_for_this_utility)
            avg_mem = sum(mems_for_this_utility) / len(mems_for_this_utility)
            avg_huis = sum(huis_for_this_utility) / len(huis_for_this_utility)
            commit_results.append({
                "utility": utility,
                "time_sec": avg_time,
                "memory_mb": avg_mem,
                "hui_count": avg_huis
            })
            print(f"AVERAGE for {utility}: Time={avg_time:.2f}s, Memory={avg_mem:.2f}MB, HUIs={avg_huis:.0f}\n")
            
    return commit_results


# --- MAIN EXECUTION ---
all_results = {}
original_branch = ""
original_directory = os.getcwd()

try:
    os.chdir(git_repo_directory)
    original_branch = subprocess.check_output(["git", "rev-parse", "--abbrev-ref", "HEAD"]).decode("utf-8").strip()
    print(f"Git repo located. Original branch is '{original_branch}'.\n")

    for name, commit_hash in commits_to_test.items():
        print("\n" + "="*60)
        print(f"Processing commit: {name} ({commit_hash})")
        print("="*60)

        os.chdir(git_repo_directory)
        print(f"Checking out commit {commit_hash}...")
        subprocess.run(["git", "checkout", commit_hash], check=True, capture_output=True)

        os.chdir(java_project_root)
        print("Recompiling Java source code...")
        
        if not os.path.exists("sources.txt"):
            print("COMPILATION FAILED: 'sources.txt' not found in the project root.")
            continue

        os.makedirs("bin", exist_ok=True)
        compile_process = subprocess.run(java_compile_command, capture_output=True, text=True)
        
        if compile_process.returncode != 0:
            print("COMPILATION FAILED!")
            print(compile_process.stderr)
            continue 
        print("Compilation successful.")
        
        all_results[name] = run_benchmark_for_commit(name)

finally:
    if original_branch:
        os.chdir(git_repo_directory)
        print(f"\nReturning to original branch: '{original_branch}'")
        subprocess.run(["git", "checkout", original_branch], check=True, capture_output=True)
    
    os.chdir(original_directory)
    print(f"Returned to original directory: {original_directory}")


# --- PLOTTING COMPARATIVE RESULTS ---
if all_results:
    print("\n" + "="*70)
    print("--- Final Comparative Results Summary ---")
    print("="*70)

    fig, (ax1, ax2, ax3) = plt.subplots(3, 1, figsize=(12, 20), sharex=False)
    fig.suptitle('HUIM-ACO Performance Comparison by Version', fontsize=18)
    
    colors = ['#1f77b4', '#ff7f0e', '#2ca02c', '#d62728', '#9467bd']
    markers = ['^', 'o', 's', 'x', 'D']
    
    commit_names = list(all_results.keys())
    num_versions = len(commit_names)
    
    if not commit_names or not all_results[commit_names[0]]:
        print("\nNo results to plot.")
    else:
        utilities_for_plot = [r['utility'] for r in all_results[commit_names[0]]]
        x = np.arange(len(utilities_for_plot))
        width = 0.25

        for i, (name, results) in enumerate(all_results.items()):
            if not results:
                continue
                
            print(f"\nResults for: {name}")
            print(f"{'Utility':>12} | {'Avg Time (sec)':>15} | {'Avg Memory (MB)':>15} | {'Avg HUI Count':>15}")
            print("-" * 70)
            
            times_for_plot = [r['time_sec'] for r in results]
            mems_for_plot = [r['memory_mb'] for r in results]
            huis_for_plot = [r['hui_count'] for r in results]

            for res in results:
                print(f"{res['utility']:>12} | {res['time_sec']:>15.2f} | {res['memory_mb']:>15.2f} | {res['hui_count']:>15.0f}")
            
            color = colors[i % len(colors)]
            marker = markers[i % len(markers)]

            ax1.plot(utilities_for_plot, times_for_plot, marker=marker, linestyle='-', color=color, label=name)
            
            bar_position = x - width * ((num_versions -1) / 2) + i * width
            ax2.bar(bar_position, mems_for_plot, width, label=name, color=color)
            
            ax3.plot(utilities_for_plot, huis_for_plot, marker='d', linestyle='--', color=color, label=name)

        ax1.set_ylabel('Avg. Time (in sec)', fontsize=12)
        ax1.set_title('Execution Time Comparison', fontsize=14)
        ax1.grid(True, linestyle=':')
        ax1.legend()
        ax1.set_xticks(utilities_for_plot)
        ax1.set_xticklabels([str(u) for u in utilities_for_plot])

        ax2.set_ylabel('Avg. Peak Memory (MB)', fontsize=12)
        ax2.set_title('Peak Memory Usage Comparison', fontsize=14)
        ax2.grid(True, axis='y', linestyle=':')
        ax2.legend()
        ax2.set_xticks(x)
        ax2.set_xticklabels([str(u) for u in utilities_for_plot])
        
        ax3.set_ylabel('Avg. HUI Count', fontsize=12)
        ax3.set_title('Number of High-Utility Itemsets Found', fontsize=14)
        ax3.set_xlabel('Minimum utility', fontsize=12)
        ax3.set_xticks(utilities_for_plot)
        ax3.set_xticklabels([str(u) for u in utilities_for_plot])
        ax3.grid(True, linestyle=':')
        ax3.legend()
        
        plt.tight_layout(rect=[0, 0, 1, 0.96])
        plt.savefig('huim_aco_comparison_performance.png', dpi=300)
        print("\nGenerated comparative plot: 'huim_aco_comparison_performance.png'")
        plt.show()

else:
    print("\nNo successful runs were completed. Cannot generate results.")

