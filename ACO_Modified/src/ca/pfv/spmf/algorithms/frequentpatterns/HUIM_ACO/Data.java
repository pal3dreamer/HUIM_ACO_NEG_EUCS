package ca.pfv.spmf.algorithms.frequentpatterns.HUIM_ACO;

import java.io.FileReader;
import java.io.IOException;
import java.io.LineNumberReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class Data {
    
    private Map<Integer, Integer> itemAndTWU = new HashMap<>();
    private Map<Pair, Integer> eucsMatrix = new HashMap<>();
    private Integer[][] database;
    private Integer[] transactionUtilityList;
    private Integer databaseHigh;
    private List<Integer> HTWUs_1 = new ArrayList<>();

    public static class Pair {
        int item1;
        int item2;

        public Pair(int item1, int item2) {
            this.item1 = Math.min(item1, item2);
            this.item2 = Math.max(item1, item2);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Pair pair = (Pair) o;
            return item1 == pair.item1 && item2 == pair.item2;
        }

        @Override
        public int hashCode() {
            return Objects.hash(item1, item2);
        }
    }
    
    public Data() {
    }

    public void calculateTwu(String input) throws IOException {
        LineNumberReader reader = null;
        String thisLine;
        try {
            reader = new LineNumberReader(new FileReader(input));
            while ((thisLine = reader.readLine()) != null) {
                if (thisLine.isEmpty() || thisLine.charAt(0) == '#' || thisLine.charAt(0) == '%' || thisLine.charAt(0) == '@') {
                    continue;
                }
                String split[] = thisLine.split(":");
                String items[] = split[0].split(" ");
                int transactionUtility = Integer.parseInt(split[1]);

                for (int i = 0; i < items.length; i++) {
                    Integer Item = Integer.parseInt(items[i]);
                    Integer twu = this.itemAndTWU.get(Item);
                    twu = (twu == null) ? transactionUtility : twu + transactionUtility;
                    this.itemAndTWU.put(Item, twu);
                }

                for (int i = 0; i < items.length; i++) {
                    for (int j = i + 1; j < items.length; j++) {
                        int item1 = Integer.parseInt(items[i]);
                        int item2 = Integer.parseInt(items[j]);
                        Pair pair = new Pair(item1, item2);
                        int eucs = eucsMatrix.getOrDefault(pair, 0);
                        eucs += transactionUtility;
                        eucsMatrix.put(pair, eucs);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    public void removeLowTWU(String input, int min_utility) throws IOException {
        this.HTWUs_1 = new ArrayList<>(this.itemAndTWU.keySet());
        Iterator<Map.Entry<Integer, Integer>> iterator = itemAndTWU.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Integer> entry = iterator.next();
            int item = entry.getKey();
            int twu = entry.getValue();

            if (twu < min_utility) {
                iterator.remove();
                HTWUs_1.remove(Integer.valueOf(item));
            }
        }
    }

    public void readDatabase(String input) throws IOException {
        LineNumberReader reader = null;
        String thisLine;
        try {
            reader = new LineNumberReader(new FileReader(input));
            int transactionCount = 0;
            while ((thisLine = reader.readLine()) != null) {
                if (thisLine.isEmpty() || thisLine.charAt(0) == '#' || thisLine.charAt(0) == '%' || thisLine.charAt(0) == '@') {
                    continue;
                }
                transactionCount++;
            }
            this.databaseHigh = transactionCount;
            this.database = new Integer[this.databaseHigh][HTWUs_1.size()];
            this.transactionUtilityList = new Integer[this.databaseHigh];
            reader.close();

            reader = new LineNumberReader(new FileReader(input));
            int transactionIndex = 0;
            while ((thisLine = reader.readLine()) != null) {
                if (thisLine.isEmpty() || thisLine.charAt(0) == '#' || thisLine.charAt(0) == '%' || thisLine.charAt(0) == '@') {
                    continue;
                }

                String[] split = thisLine.split(":");
                String[] items = split[0].split(" ");
                String[] utilitys = split[2].split(" ");

                this.transactionUtilityList[transactionIndex] = Integer.parseInt(split[1]);

                for (int i = 0; i < items.length; i++) {
                    int item = Integer.parseInt(items[i]);
                    if (HTWUs_1.contains(item)) {
                        int utility = Integer.parseInt(utilitys[i]);
                        database[transactionIndex][HTWUs_1.indexOf(item)] = utility;
                    }
                }
                transactionIndex++;
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    // --- ALL METHODS BELOW ARE NOW AT THE CORRECT LEVEL ---
    
    public void sortHTWUs_1() {
        Collections.sort(HTWUs_1);
    }

    public Integer[][] getDatabase() {
        return database;
    }

    public Map<Integer, Integer> getItemAndTWU() {
        return itemAndTWU;
    }
    
    public List<Integer> getHTWUs_1() {
        return HTWUs_1;
    }

    public Integer[] getTransactionUtilityList() {
        return transactionUtilityList;
    }
    
    public Map<Pair, Integer> getEucsMatrix() {
        return eucsMatrix;
    }
}
