package ca.pfv.spmf.algorithms.frequentpatterns.HUIM_ACO;

import java.util.Map;

/*
 * Copyright (c) 2020 Wei Song, Jiakai Nan
 * 
 * This file is part of the SPMF DATA MINING SOFTWARE *
 * (http://www.philippe-fournier-viger.com/spmf).
 * 
 * 
 * SPMF is free software: you can redistribute it and/or modify it under the *
 * terms of the GNU General Public License as published by the Free Software *
 * Foundation, either version 3 of the License, or (at your option) any later *
 * version. *
 * 
 * SPMF is distributed in the hope that it will be useful, but WITHOUT ANY *
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 * *
 * 
 * You should have received a copy of the GNU General Public License along with
 * * SPMF. If not, see <http://www.gnu.org/licenses/>..
 * 
 */
import java.util.ArrayList;
import java.util.List;

import org.roaringbitmap.RoaringBitmap;
/**
 * This class represents an ant as used by the HUIM-ACO algorithm.
 * @author Jiakai Nan, Wei Song
 * @see AlgoHUIMMACO
 */
public class Ant implements Comparable<Ant> {
 
 private Data data;

    private RoaringBitmap bitSet;
    private int foodSize;
    private int foodTWU;
    private int currentFood;
    private int passFood;
    private List<Integer> existedFoods;
    private List<Integer> noExistedFoods;
    private static List<Integer> existPheromones = new ArrayList<Integer>();
    private static List<Double> decisionTable = new ArrayList<Double>();

    public void setFoodSize(int foodSize) {
        this.foodSize = foodSize;
    }

    /**
     * Constructor
     */
    public Ant(Data data){
        bitSet = new RoaringBitmap();
        this.data = data;
    }

    /**
     * Constructor
     * @param length length of the ant
     */
    public Ant(int length, Data data){
        this.bitSet = new RoaringBitmap();
        this.existedFoods = new ArrayList<Integer>();
        this.noExistedFoods = new ArrayList<Integer>();
        this.data = data;

        for(int i = 0; i < length; i++) {
            noExistedFoods.add(i);
        }

    }

    /**
     * Set the food (TWU)
     * @param foodTWU the food (TWU)
     */
    public void setFoodTWU(int foodTWU) {
        this.foodTWU = foodTWU;
    }

    /** Set the existing food
     * 
     * @param existedFoods the existing food as a list of integers
     */
    public void setExistedFoods(List<Integer> existedFoods) {
        this.existedFoods = existedFoods;
    }

    /** Get the food (TWU)
     * 
     * @return the food (TWU) as an integer
     */
    public int getFoodTWU() {
        return foodTWU;
    }

    /**
     * Get the existing pheromones
     * @return a list of integers
     */
    public static List<Integer> getExistPheromones() {
        return existPheromones;
    }

    /**
     * Get the decision table
     * @return a list of double values
     */
    public static List<Double> getDecisionTable() {
        return decisionTable;
    }

    /** Get the existing foods
     * 
     * @return the existing foods as a list of integers
     */
    public List<Integer> getExistedFoods() {
        return existedFoods;
    }

    /**
     * Get the non existing food
     * @return a list of integers
     */
    public List<Integer> getNoExistedFoods() {
        return noExistedFoods;
    }
    public int getNoFood(int index){
        return this.noExistedFoods.get(index);
    }

    /** Set the existed food
     * 
     * @param index an index
     */
    public void setExistedFoods(int index) {
        if(!this.existedFoods.contains(index)){
            this.existedFoods.add(index);
            if(this.noExistedFoods.indexOf(index)==-1)
            {
                System.out.println("index"+index);
            }

            this.noExistedFoods.remove(this.noExistedFoods.indexOf(index));
        }
    }

    /** Set the non existing food
     * 
     * @param noExistedFoods a list of integers
     */
    public void setNoExistedFoods(List<Integer> noExistedFoods) {
        this.noExistedFoods = noExistedFoods;
    }

    /** Get the food size
     * 
     * @return the food size
     */
    public int getFoodSize() {
        return foodSize;
    }

    /** Get the bitset of this ant 
     * 
     * @return a BitSet object
     */
    public RoaringBitmap getBitSet(){
        return this.bitSet;
    }

    /**
     * Set the biset of this ant
     * @param bitSet a BitSet
     */
    public void setBitSet(RoaringBitmap bitSet) {
        this.bitSet = bitSet;
    }

    public boolean isOwnFood(int index){

        return this.getBitSet().contains(index);
    }

    public Ant setFood(int bitIndex){
        this.bitSet.add(bitIndex);
        return this;
    }


    public void setCurrentFood(int currentItem){
        this.currentFood = currentItem;
    }

    public void setPassFood(int passItem){
        this.passFood = passItem;
    }

    public int getPassFood(){
        return this.passFood;
    }

    public int getCurrentFood(){
        return  this.currentFood;
    }

    /**
     * Searches for the next food (item) for the ant to move to.
     * This version incorporates the EUCS pruning strategy to filter unpromising items
     * before making a selection with the roulette wheel.
     *
     * @param HTWUs_1     List of high-TWU items.
     * @param huis        The current set of found HUIs.
     * @param roulette    The roulette wheel for selection.
     * @param minUtility  The minimum utility threshold.
     * @return The index of the next item to move to, or -2 if no valid items are left.
     */
    public int searchFood(List<Integer> HTWUs_1, HUIS huis, Roulette roulette, int minUtility) {
        int toItem = 0;
        // Get the actual item ID of the current food, not just its index
        int current_item_id = data.getHTWUs_1().get(this.getCurrentFood());
        
        // --- TEMPORARY DEBUG PRINT ---
        //System.out.println("\n--- Ant at item " + current_item_id + " is checking next moves ---");
        // -----------------------------
        Map<Data.Pair, Integer> eucsMatrix = data.getEucsMatrix();

        java.util.Iterator<Integer> iter = this.getNoExistedFoods().iterator();
        while (iter.hasNext()) {
            Integer nextItemIndex = iter.next();
            // Get the actual item ID of the next potential food
            int next_item_id = data.getHTWUs_1().get(nextItemIndex);

            // --- CORRECTED PAIR CREATION ---
            // Create the pair using two actual item IDs for a correct lookup
            Data.Pair pair = new Data.Pair(current_item_id, next_item_id);
            int eucs = eucsMatrix.getOrDefault(pair, 0);

            // --- TEMPORARY DEBUG PRINT ---
            //System.out.print("  > Considering item " + next_item_id + ". EUCS(" + current_item_id + ", " + next_item_id + ") = " + eucs + ". ");
            // -----------------------------


            if (eucs < minUtility) {
                // --- TEMPORARY DEBUG PRINT ---
                //System.out.println("Result: PRUNED (since " + eucs + " < " + minUtility + ")");
                // -----------------------------
                iter.remove();
            } else {
                // --- TEMPORARY DEBUG PRINT ---
                //
                // System.out.println("Result: KEPT (since " + eucs + " >= " + minUtility + ")");
                // -----------------------------
            }
        }

        // The rest of the method remains the same...
        do {
            if (this.getNoExistedFoods().size() != 0) {
                do {
                    if (roulette.getChanged()) {
                        toItem = huis.getBestItemIndex().get(roulette.whirlRoulette());
                    } else {
                        toItem = roulette.whirlRoulette();
                    }
                } while (!this.getNoExistedFoods().contains((Integer) toItem));
            } else {
                return -2;
            }
        } while (this.isOwnFood(toItem));
        
        return toItem;
    }

    public int makedecision(List<Double> decisionTable){
        double randNum = Math.random();
        int selectedPheromones = -1;

        if(decisionTable.isEmpty()){
            // --- CORRECTED FALLBACK ---
            // If the decision table is empty, choose a random available item.
            if (this.getNoExistedFoods().isEmpty()) {
                return -2; // No items left to choose
            }
            return this.getNoExistedFoods().get((int) (Math.random() * this.getNoExistedFoods().size()));
        }

        // ... rest of the method
        for(int i = 0; i < decisionTable.size(); i++){
            if(i==0){
                if ((randNum >= 0 ) && randNum < decisionTable.get(0)){
                    selectedPheromones = existPheromones.get(0);
                    break;
                }
            }else if ((randNum > decisionTable.get(i-1)) && randNum <= decisionTable.get(i))
            {
                selectedPheromones = existPheromones.get(i);
                break;
            }
        }
        
        if(selectedPheromones == -1){
            // --- CORRECTED FALLBACK ---
            if (this.getNoExistedFoods().isEmpty()) {
                return -2; // No items left to choose
            }
            return this.getNoExistedFoods().get((int) (Math.random() * this.getNoExistedFoods().size()));
        }

        return selectedPheromones;
    }

    public int selectedMaximumPheromones(double [][] globalPheromones){
        int maximumPheromonesIndex = -1;
        double maximumPheromones = 0;

        if (this.getNoExistedFoods().isEmpty()) {
            return -1; // No items left
        }

        for(int i = 0; i < this.getNoExistedFoods().size(); i++){
            if(this.currentFood < this.getNoFood(i)){
                if(maximumPheromones <= globalPheromones[this.currentFood][this.getNoFood(i)]){
                    maximumPheromones = globalPheromones[this.currentFood][this.getNoFood(i)];
                    maximumPheromonesIndex = this.getNoFood(i);
                }
            }else {
                if(maximumPheromones  <= globalPheromones[this.getNoFood(i)][this.currentFood]){
                    maximumPheromones = globalPheromones[this.getNoFood(i)][this.currentFood];
                    maximumPheromonesIndex =this.getNoFood(i);
                }
            }
        }
        
        if(maximumPheromonesIndex == -1){
            // --- CORRECTED FALLBACK ---
            // If no pheromone path is found, choose a random available item.
            return this.getNoExistedFoods().get((int) (Math.random() * this.getNoExistedFoods().size()));
        }

        return maximumPheromonesIndex;
    }

    public void judgeFoodSize(List<Integer> tansLists,List<Integer> itemList, Integer[][] database, List<Integer> HTWUs_1,Integer [] transactionUtilityList){
        int foodSize = 0;
        int foodTWU = 0;
        for(int y = 0; y < tansLists.size(); y++){
            for(int x = 0;x < itemList.size();x++){

 //               System.out.println("y:"+tansLists.get(y)+"  "+"x:"+itemList.get(x)+" "+database[tansLists.get(y)][itemList.get(x)]);
                foodSize+=database[tansLists.get(y)][itemList.get(x)];
            }
            foodTWU+=transactionUtilityList[tansLists.get(y)];
        }
        this.foodTWU=foodTWU;
        this.foodSize =foodSize;
    }
    public void judgeFoodSize(List<Integer> tansLists,List<Integer> itemList, Integer[][] database, List<Integer> HTWUs_1){
        int foodSize = 0;
        for(int y = 0; y < tansLists.size(); y++){
            for(int x = 0;x < itemList.size();x++){

                //               System.out.println("y:"+tansLists.get(y)+"  "+"x:"+itemList.get(x)+" "+database[tansLists.get(y)][itemList.get(x)]);
                foodSize+=database[tansLists.get(y)][itemList.get(x)];
            }
        }
        this.foodSize =foodSize;
    }
    public boolean isPurchasedItemset(List<Integer> transactionLists,List<Integer> itemsIndex,Integer[][] database,List<ItemBitmap> itemsBitmap){

        List<Integer> otherItemsIndex = new ArrayList<>();
        //find the place of items in the ant tour
        for (int i : this.bitSet) {
            itemsIndex.add(i);
            otherItemsIndex.add(i);
        }

//        System.out.println("食物索引："+itemsIndex);

        RoaringBitmap judgedAnt = new RoaringBitmap();    //each itemBitmap in the ant tour
        RoaringBitmap midValue = new RoaringBitmap();

        judgedAnt = itemsBitmap.get(itemsIndex.get(0).intValue()).getItemBitmap().clone();

//        System.out.println(itemsBitmap.get(itemsIndex.get(0).intValue()).getItem());
//        System.out.println(judgedAnt);

        midValue = judgedAnt.clone();

//        System.out.println(itemsBitmap.get(itemsIndex.get(0).intValue()).getItem());
//        System.out.println(itemsBitmap.get(itemsIndex.get(0).intValue()).getItemBitmap());

        for (int i = 1; i < otherItemsIndex.size(); ++i) {
            RoaringBitmap itemBitmap = itemsBitmap.get(otherItemsIndex.get(i).intValue()).getItemBitmap();

            judgedAnt.and(itemBitmap);

//            System.out.println(itemsBitmap.get(itemsIndex.get(i).intValue()).getItem());
//            System.out.println(itemsBitmap.get(itemsIndex.get(i).intValue()).getItemBitmap());
//            System.out.println(judgedAnt);
            //处理结尾为空的情况
            if (i == itemsBitmap.size() - 1) {
                if (judgedAnt.getCardinality() == 0) {
                    this.bitSet.remove(otherItemsIndex.get(i).intValue());
                    itemsIndex.remove(otherItemsIndex.get(i));
                }
                break;
            }
            if (judgedAnt.getCardinality() != 0) {
                midValue = judgedAnt.clone();
            } else {
                judgedAnt = midValue.clone();
                this.bitSet.remove(otherItemsIndex.get(i).intValue());
                itemsIndex.remove(otherItemsIndex.get(i));
            }
        }

//        System.out.println("清除后的索引："+this.bitSet);

//        System.out.println(judgedAnt);
        if (judgedAnt.getCardinality() == 0) {
//            System.out.println("transactionLists"+transactionLists);
            return false;
        } else {
   // Iterate over the set bits in a RoaringBitmap
   for (int tid : judgedAnt) {
    transactionLists.add(tid);
   }

//            System.out.println("transactionLists"+transactionLists);
            return true;
        }
    }


    public void releasePheromones(AntColony antColony,Integer minUtility){
       // System.out.println("当前节点："+this.getCurrentFood()+"  "+this.getPassFood());
        if(this.getCurrentFood()<this.getPassFood()){
            antColony.setGlobalPheromones(this.getCurrentFood(),this.getPassFood(),(this.getFoodSize()/minUtility.doubleValue()));
        }else{
            antColony.setGlobalPheromones(this.getPassFood(),this.getCurrentFood(),(this.getFoodSize()/minUtility.doubleValue()));
        }
    }
    public void releasePheromones(AntColony antColony){
        // System.out.println("当前节点："+this.getCurrentFood()+"  "+this.getPassFood());
        if(this.getCurrentFood()<this.getPassFood()){
            antColony.setGlobalPheromones(this.getCurrentFood(),this.getPassFood(),0.0);
        }else{
            antColony.setGlobalPheromones(this.getPassFood(),this.getCurrentFood(),0.0);
        }
    }
    public void initializeDecisionTable(double [][] globalPheromones){
        //the sum of pheromones value of each eage no searched
        double PheromonesSum = 0;
        //the sum of pheromones frome first pheromones to the pheromones
        double eachPheromonesSum = 0;
        //the proportion of the HTWUSum in twuSum
        double proportion = 0;

        //caculate the allHtwuSum
        for(int i = 0; i < this.getNoExistedFoods().size(); i++){


            if(this.currentFood<this.getNoFood(i)){
                PheromonesSum += globalPheromones[this.currentFood][this.getNoFood(i)];
            }else{
                PheromonesSum += globalPheromones[this.getNoFood(i)][this.currentFood];
            }

        }
        //caculate the eachHtwuSum
        for(int i = 0; i < this.getNoExistedFoods().size(); i++){

            if(this.currentFood<this.getNoFood(i)){
                if(globalPheromones[this.currentFood][this.getNoFood(i)] != 0)
                {
                    eachPheromonesSum += globalPheromones[this.currentFood][this.getNoFood(i)];
                    proportion = eachPheromonesSum/PheromonesSum;
                    decisionTable.add(proportion);
                    existPheromones.add(this.getNoExistedFoods().get(i));
                }

            }else{
                if(globalPheromones[this.getNoFood(i)][this.currentFood] != 0) {
                    eachPheromonesSum += globalPheromones[this.getNoFood(i)][this.currentFood];
                    proportion = eachPheromonesSum/PheromonesSum;
                    decisionTable.add(proportion);
                    existPheromones.add(this.getNoExistedFoods().get(i));
                }

            }
        }
    }

    public void copyTo(Ant ant){
        ant.setBitSet(this.bitSet.clone());
        ant.setFoodSize(this.foodSize);
        ant.setFoodTWU(this.foodTWU);
        ant.setCurrentFood(this.currentFood);
        ant.setPassFood(this.passFood);
        ant.getExistedFoods().clear();
        ant.getNoExistedFoods().clear();
        for(Integer itemIndex: this.getExistedFoods()){
            ant.getExistedFoods().add(itemIndex);
        }
        for(Integer itemIndex: this.getNoExistedFoods()){
            ant.getNoExistedFoods().add(itemIndex);
        }

    }


    @Override
    public int compareTo(Ant o) {
        return o.getFoodSize()-this.getFoodSize();
    }
}