import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import javafx.util.Pair;

public class Node implements Serializable{

    private Fullchain blockchain;
    private PrivateKey prikey;
    private PublicKey pubkey;
    public ArrayList<UTXO> pending; //for just used unspents
    private MemPool mem;
    private boolean receving;
    private double fee;

    public Node (Fullchain blockchain, String file1, String file2){
        this.blockchain = blockchain;
        setKeys(file1, file2);
        this.pending = new ArrayList<>();
        this.mem = new MemPool();
        this.receving = false;
        this.fee = 0;
    }

    public void setChain(Fullchain chain){
        this.blockchain = chain;
    }

    public void setRecevingState(boolean state){
        this.receving = state;
    }

    public boolean getRecevingState(){
        return this.receving;
    }

    public MemPool getMemPool(){
        return this.mem;
    }
    

    public void setKeys(String file1, String file2){
        
        FileInputStream fileIn = null;
        FileInputStream fileIn2 = null;
            

        try{
            fileIn = new FileInputStream(file1);
            fileIn2 = new FileInputStream(file2);
        }
        catch(FileNotFoundException e){
        
            try{
                KeyPair pair = Help.GenerateKeyPair();
                this.prikey = pair.getPrivate();
                this.pubkey = pair.getPublic();
                System.out.println(Help.KeyToStr(this.pubkey.getEncoded()));
                System.out.println(Help.KeyToStr(this.prikey.getEncoded()));

                FileOutputStream fileOutputStream = new FileOutputStream(file1);
                ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);
                //Writing the Dog object 
                objectOutputStream.writeObject(this.pubkey);
                //Close the ObjectOutputStream
                objectOutputStream.close();
                fileIn = new FileInputStream(file1);

                FileOutputStream fileOutputStream2 = new FileOutputStream(file2);
                ObjectOutputStream objectOutputStream2 = new ObjectOutputStream(fileOutputStream2);
                //Writing the Dog object 
                objectOutputStream2.writeObject(this.prikey);
                //Close the ObjectOutputStream
                objectOutputStream2.close();
                fileIn2 = new FileInputStream(file2);
            }catch(IOException a){
                a.printStackTrace();
            }

        }

        try {
            ObjectInputStream objectInputStream = new ObjectInputStream(fileIn);
            this.pubkey = (PublicKey) objectInputStream.readObject();
            if(!(this.pubkey instanceof PublicKey)){
                System.out.println("Key format incorrect");
                System.exit(0);
            }

            ObjectInputStream objectInputStream2 = new ObjectInputStream(fileIn2);
            this.prikey = (PrivateKey) objectInputStream2.readObject();
            if(!(this.prikey instanceof PrivateKey)){
                System.out.println("Key format incorrect");
                System.exit(0);
            }

            byte[] byteArray = new byte[4];
            byte[] signature = Help.getSig(byteArray, this.prikey);
            
            boolean sigcheck =  Verify.check(this.pubkey.getEncoded(), byteArray, signature);
            if (!sigcheck){
                System.out.println("Key not in pair");
                System.exit(0);
            }

            objectInputStream.close();
            objectInputStream2.close();
            
        }catch (Exception e){
            e.printStackTrace();
        }
    }


    public synchronized ArrayList<Transaction> getTransactions(){
        return this.mem.getTransactions();
    }

    public synchronized ArrayList<Transaction> getbestTransactions(UTXOPool pool){
        return this.mem.getbestTransactions(pool);
    }

    public void addMem(Transaction tx){
        this.mem.add(tx);
    }

    public synchronized Transaction removeMem(Transaction tx){
        return this.mem.remove(tx);
    }

    public synchronized Transaction removeMem(String tx){
        return this.mem.remove(tx);
    }

    public synchronized Transaction getMem(Transaction tx){
        return this.mem.getTransaction(tx);
    }

    public synchronized Transaction getMem(String tx){
        return this.mem.getTransaction(tx);
    }

    public synchronized PublicKey getPK(){
        return pubkey;
    }

    public synchronized PrivateKey getPVK(){
        return prikey;
    }

    public synchronized byte[] getRawPK(){
        
        return pubkey.getEncoded();
    }

    public synchronized byte[] getRawPVK(){
        return prikey.getEncoded();
    }

    public synchronized void showUTs(){
        for ( UTXO key : this.blockchain.getUtxoPool().getMap().keySet() ) {
            System.out.println( Help.HashToStr(key.getTxHash()) );
        }
    }

    public void resetFee(){
        this.fee = 0;
    }

    public synchronized boolean Valid_Tx(Transaction tx){

        
        ArrayList<Transaction.Input> inputs= tx.getInputs();
        
        ArrayList<Transaction.Output> outputs= tx.getOututs();

        if (Arrays.equals(tx.getHash(), Help.GPH)){
            return true;
        }

        if (inputs.size() == 0 && outputs.size() == 0){
            return true;
        }
        else if (inputs.size() == 0 ^ outputs.size() == 0){
            return false;
        }
        
        double TotalValue = 0;
        double TotalRequirement = 0;


        for (int i = 0; i < inputs.size(); i++){

            Transaction.Input input = inputs.get(i);


            UTXO utxo = new UTXO(input.getPreHash(), input.getIndex());
            // System.out.println(Help.HashToStr(input.getPreHash()));


            Transaction.Output out = this.getUtxoPool().getTxOutput(utxo);

            
            

            if (Arrays.equals(input.getPreHash(), Help.GPH)){
                return true;
            }

            if (out==null){
                System.out.println("can't find");
                return false;
            }
            else{
                double value = out.getValue();
                String script = out.getScript();
                byte[] sig = input.getSig();
                byte[] address = input.getAddress();
                byte[] msg = tx.TransactionToSigh(i);
                String command = Help.HashToStr(msg)+ " " + Help.HashToStr(sig)+" "+Help.KeyToStr(address)+" "+script;

                
                boolean verify_result = Verify.tx_verification(command);
                if (!verify_result){
                    System.out.println("Sig incorrect");
                    return false;
                }
 

                TotalValue = TotalValue + value;
                this.pending.add(utxo);
            }
            

        }
        
        for (int i = 0; i < outputs.size(); i++){
            Transaction.Output out = tx.getOutput(i);
            TotalRequirement = TotalRequirement + out.getValue();
        }
        // System.out.println(TotalRequirement);
        // System.out.println("------------------------------");  
        // System.out.println(TotalValue);

        if(TotalRequirement>TotalValue){
            return false;
        }
        if(TotalRequirement<TotalValue){
            this.fee = this.fee+(TotalValue-TotalRequirement);
        }
        // System.out.println("Tx correct");       
        return true;

    }

    public synchronized boolean Valid_Tx_On_Branch(Transaction tx, UTXOPool pool){

        
        ArrayList<Transaction.Input> inputs= tx.getInputs();
        
        ArrayList<Transaction.Output> outputs= tx.getOututs();

        if (Arrays.equals(tx.getHash(), Help.GPH)){
            return true;
        }

        if (inputs.size() == 0 && outputs.size() == 0){
            return true;
        }
        else if (inputs.size() == 0 ^ outputs.size() == 0){
            return false;
        }
        
        double TotalValue = 0;
        double TotalRequirement = 0;


        for (int i = 0; i < inputs.size(); i++){

            Transaction.Input input = inputs.get(i);


            UTXO utxo = new UTXO(input.getPreHash(), input.getIndex());

            

            Transaction.Output out = pool.getTxOutput(utxo);
            

            if (Arrays.equals(input.getPreHash(), Help.GPH)){
                return true;
            }

            if (out==null){
                System.out.println("can't find");
                return false;
            }
            else{
                double value = out.getValue();
                String script = out.getScript();
                byte[] sig = input.getSig();
                byte[] address = input.getAddress();
                byte[] msg = tx.TransactionToSigh(i);
                String command = Help.HashToStr(msg)+ " " + Help.HashToStr(sig)+" "+Help.KeyToStr(address)+" "+script;

                boolean verify_result = Verify.tx_verification(command);
                if (!verify_result){
                    System.out.println("Sig incorrect");
                    return false;
                }
 
                TotalValue = TotalValue + value;
                this.pending.add(utxo);
            }
            

        }
        
        for (int i = 0; i < outputs.size(); i++){
            Transaction.Output out = tx.getOutput(i);
            TotalRequirement = TotalRequirement + out.getValue();
        }
        // System.out.println(TotalRequirement);
        // System.out.println("------------------------------");  
        // System.out.println(TotalValue);

        if(TotalRequirement!=TotalValue){
            return false;
        }
        // System.out.println("Tx correct");       
        return true;

    }

    public synchronized boolean addBlock(Block block){

        return this.blockchain.addBlock(block);
    }

    public synchronized Block getLast(){
        return this.blockchain.getLast();
    }

    public synchronized boolean ChainValidation(){
        boolean validation = this.blockchain.ChainValidation();
        return validation;
    }

    public synchronized byte[] getTarget(){
        return blockchain.getTarget();
    }

    public synchronized Block getBlock(byte[] prevtx){
        return this.blockchain.getBlock(prevtx);
    }
    
    public synchronized void removeBlock(byte[] hash){
        this.blockchain.removeBlock(hash);
    }

    public synchronized void showBlock(){
        this.blockchain.showBlock();
    }

    public synchronized void showBlockOrdered(){
        this.blockchain.showBlockOrdered();
    }

    public synchronized byte[] getReward(byte[] block){
        Block b = this.blockchain.getBlock(block);
        if (b!=null){
            return b.getReward();
        }
        else{
            return null;
        }
    }

    public synchronized void addAllUtxos(Block block){

        for (Transaction tx:block.geTransactions()){
            ArrayList<Transaction.Output> outputs = tx.getOututs();
            for (Transaction.Output output: outputs){
                UTXO unspent = new UTXO(tx.getHash(), outputs.indexOf(output));
                this.blockchain.getUtxoPool().addUTXO(unspent, output);
            }
        }
    }

    public synchronized void showPool(){
        System.out.println("Pool: ");
        this.blockchain.getUtxoPool().getMap().forEach((key, value) -> System.out.println(value.getValue()));
    }

    public synchronized UTXOPool getUtxoPool(){
        return this.blockchain.getUtxoPool();
    }

    public synchronized Block packaging(ArrayList<Transaction> txs){

        
        
        for(Transaction tx:txs){
            
            boolean tx_validation = this.Valid_Tx(tx);
            System.out.println("Transaction " + Help.HashToStr(tx.getHash()) + ": " +tx_validation);

            if (tx_validation == false){
                for (Transaction rtx: txs){
                    getMemPool().add(rtx);
                    // System.out.println("ADDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD");
                }
                this.pending.clear();
                this.mem.remove(tx);
                //need to drop invalid one !!!!!!!!!!!!!!!!!!!!!!
                return null;
            }
            
        }

        Block block = new Block(this.blockchain.getTarget(), this.blockchain.getHeight()+1, txs, this.getRawPK(), this.fee);

        return block;
    
        

    }

    public synchronized boolean verifyBlock(Block block){
        if(!block.check_validation(this.blockchain.getDifficyly())){
            return false;
        }

        ArrayList<Transaction> txs = block.geTransactions();
        this.pending.clear();
        
        for(Transaction tx:txs){
            boolean tx_validation = this.Valid_Tx(tx);
            System.out.println("Transaction " + Help.HashToStr(tx.getHash()) + ": " +tx_validation);
            if (tx_validation == false){
                this.pending.clear();
                return false;
            }
            
        }
        if (!Help.HashToStr(block.getHash()).equals(Help.HashToStr(block.BlockHashing()))){
            return false;
        }
        

        return true;
    }

    public synchronized boolean verifyBlockOnBranch(Block block, Pair<ArrayList<Block>, UTXOPool> Pre_pair){

        ArrayList<Transaction> txs = block.geTransactions();
        for(Transaction tx:txs){
            System.out.println("tx_validat......");
            boolean tx_validation = this.Valid_Tx_On_Branch(tx, Pre_pair.getValue());
            System.out.println("tx_validated: "+ tx_validation);

            if (tx_validation == false){
                this.pending.clear();
                return false;
            }
            
        }

        return true;
    }

    public synchronized boolean verifyBlockConnection(Block block){
        String pre = Help.HashToStr(this.blockchain.getLast().getHash());
        if (pre.equals(Help.HashToStr(block.getPrevHash()))){
            return true;
        } 
        else {
            return false;
        }

    }

    public synchronized void after_cleaning(Block block){
        
        // System.out.println("block added");
        addAllUtxos(block);
        for (UTXO tx: this.pending){
            Transaction.Output a =this.blockchain.getUtxoPool().removeUTXO(tx, Help.HashToStr(block.getHash()));
            // if (a != null){
            //     System.out.println("Spents removed!!!!!!!!!!!");
            // }
            
        }
        
        this.pending.clear();
        this.mem.clearUsed();
        

    }



    public synchronized String getBlockHashOrdered(){
        return this.blockchain.getBlockHashOrdered();
    }

    public synchronized Fullchain getChain(){
        return this.blockchain;
    }

    public ArrayList<Block> getElementsFromIndexToEnd(int startIndex) {
        ArrayList<Block> arrayList = getChain().getChain();
        if (startIndex < 0 || startIndex >= arrayList.size()) {
            throw new IndexOutOfBoundsException("Start index is out of bounds.");
        }

        return new ArrayList<>(arrayList.subList(startIndex, arrayList.size()));
    }

    public void switchBranch(List<Block> blocks, UTXOPool pool){
        System.out.print("Original height: ");
        System.out.println(this.blockchain.getHeight());
        ArrayList<Block> removed = removeBlocks(Help.HashToStr(blocks.get(0).getHash()));
        System.out.print("After remove blocks height: ");
        System.out.println(this.blockchain.getHeight());


        if (removed.size()!=0){
            Block b = removed.get(removed.size()-1);
            Pair<String, Integer> pair = new Pair<String,Integer>(Help.HashToStr(b.getHash()), b.getHeight());
            Pair<ArrayList<Block>, UTXOPool> p = new Pair<ArrayList<Block>,UTXOPool>(removed, getUtxoPool());
            
            this.getChain().getBranchMap().put(pair,p);
        }

        
        boolean first = true;
        for (Block block: blocks){
            if (first){
                first = false;
            }
            else{
                this.blockchain.addBlock(block);
            }
            
        }
        this.getChain().setUTXO(pool);
    }

    public ArrayList<Block> removeBlocks(int n) {
        if (n <= 0) {
            System.out.println("Invalid value for n. Must be greater than zero.");
            return null;
        }

        int currentHeight = blockchain.getHeight();

        if (n >= currentHeight) {
            n=blockchain.getHeight();
        }

        ArrayList<Block> removedBlocks = new ArrayList<>();
        UTXOPool backup = new UTXOPool(getUtxoPool());
        String lastHash = Help.HashToStr(blockchain.getLast().getHash());
        int lastHeight = blockchain.getLast().getHeight();

        // Remove n blocks from the chain and blockchain
        for (int i = 0; i < n; i++) {
            
            
            byte[] prevHashToRemove = blockchain.getLast().getPrevHash();
            byte[] HashToRemove = blockchain.getLast().getHash();
            
            Block removed = blockchain.getChain().remove(blockchain.getChain().size() - 1);
            
            removeBlock(HashToRemove);

            
            blockchain.setLast(blockchain.getMap().get(Help.HashToStr(prevHashToRemove)));
            removedBlocks.add(removed);
        }



        removedBlocks.add(blockchain.getLast());
        Collections.reverse(removedBlocks);
        Pair<String, Integer> key = new Pair<String,Integer>(lastHash, lastHeight);
        Pair<ArrayList<Block>, UTXOPool> value = new Pair<ArrayList<Block>,UTXOPool>(removedBlocks, backup);
        getChain().getBranchMap().put(key, value);
        
        return removedBlocks;
    }

    public Integer findDifference(List<String> list1, List<String> list2) {
        if (list1.size()>list2.size()){
            return 0;
        }
        int minLength = Math.min(list1.size(), list2.size());
        for (int i = 0; i < minLength; i++) {
            if (!list1.get(i).equals(list2.get(i))) {
                return i;
            }
        }
        
        
        if (list1.size() != list2.size()) {
            int differingIndex = minLength;
            
            return differingIndex;
        }
        
        return -1;
    }

    public ArrayList<Triplet<Integer,ArrayList<Block>,UTXOPool>> filterTripletsByValue(
        ArrayList<Triplet<Integer,ArrayList<Block>,UTXOPool>> triplets) {
            ArrayList<Triplet<Integer,ArrayList<Block>,UTXOPool>> filteredTriplets = new ArrayList<>();

        for (Triplet<Integer, ArrayList<Block>, UTXOPool> triplet : triplets) {
            if (triplet.getFirst() != -1) {
                filteredTriplets.add(triplet);
            }
        }

        return filteredTriplets;
    }

    public ArrayList<Triplet<Integer, ArrayList<Block>, UTXOPool>> getTripletsWithLongestBlocksList(
        ArrayList<Triplet<Integer, ArrayList<Block>, UTXOPool>> triplets) {
            ArrayList<Triplet<Integer, ArrayList<Block>, UTXOPool>> longestTriplets = new ArrayList<>();
        int maxLength = -1;

        for (Triplet<Integer, ArrayList<Block>, UTXOPool> triplet : triplets) {
            int currentLength = triplet.getSecond().size();
            int blockHeight = triplet.getSecond().get(currentLength-1).getHeight();
            if (blockHeight > maxLength) {
                maxLength = blockHeight;
                longestTriplets.clear(); 
                longestTriplets.add(triplet);
            }
        }

        return longestTriplets;
    }

    public ArrayList<Block> removeBlocks(String h) {

        ArrayList<Block> removedBlocks = new ArrayList<>();

        while(true) {
            byte[] prevHashToRemove = getChain().getLast().getPrevHash();
            byte[] HashToRemove = getChain().getLast().getHash();

            if (Help.HashToStr(HashToRemove).equals(h) || Help.HashToStr(HashToRemove).equals(Help.Genesis_hash)){
                break;
            }
            
 
            Block removed = getChain().getChain().remove(blockchain.getChain().size() - 1);
           
            removeBlock(HashToRemove);
    
            blockchain.setLast(blockchain.getMap().get(Help.HashToStr(prevHashToRemove)));

            removedBlocks.add(removed);
        }
        removedBlocks.add(blockchain.getLast());

        Collections.reverse(removedBlocks);
        return removedBlocks;
    }
    
    public Boolean switchBranch(Pair<Integer, List<Block>> pair){
        return false;
        
    }

    public HashMap<String, Block> getBlockPool(){
        return this.blockchain.getBlockPool();
    }
}
