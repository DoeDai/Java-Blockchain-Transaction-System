import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import javafx.util.Pair;
import java.util.HashMap;
import java.util.Iterator;  
public class Fullchain implements Serializable{

    private Block latest_block;
    private HashMap<String, Block> Blockchain;
    private HashMap<String, Block> BlockPool;
    private ArrayList<Block> Chain;
    private HashMap<Pair<String, Integer>, Pair<ArrayList<Block>, UTXOPool>> branchPoints;
    private UTXOPool utxos;
    private int difficulty;
    private int milestone;


    

    public Fullchain(){
        this.Blockchain = new HashMap<String, Block>();
        this.BlockPool = new HashMap<String, Block>();
        this.Chain = new ArrayList<>();
        this.branchPoints=new HashMap<>();
        this.utxos = new UTXOPool();
        this.difficulty = Help.difficulty;
        this.milestone=1000;

        Transaction tx = new Transaction();
        byte[] FF = new byte[32];
        Arrays.fill(FF, (byte) 0xFF);
        tx.AddInput(Help.GPH, 0, Help.GPH);
        tx.AddOutput(50, Help.GPH);
        tx.Hash();
        ArrayList<Transaction> list= new ArrayList<>();
        list.add(tx);
        
        Block Gblock = new Block(Help.GPH, 0,list,0);
        Gblock.setTimestamp(2023, 9, 25);
        this.latest_block = Gblock;
        
        
        Blockchain.put(Help.HashToStr(Gblock.getHash()), Gblock);
        Chain.add(Gblock);

    }

    public boolean containBlock(String block){
        Block b = this.Blockchain.get(block);
        if (b == null){
            return false;
        }
        else{
            return true;
        }
    }

    public void removeEntriesWithIntegerSmallerThan() {
        Iterator<Map.Entry<Pair<String, Integer>, Pair<ArrayList<Block>, UTXOPool>>> iterator = branchPoints.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Pair<String, Integer>, Pair<ArrayList<Block>, UTXOPool>> entry = iterator.next();
            int height = entry.getKey().getValue();
            
            if (height+5 < getHeight()) {
                iterator.remove();
            }
        }
    }

    public boolean addBlock(Block block){
        byte[] lastHash = latest_block.getHash();
        boolean connection = Arrays.equals(lastHash, block.getPrevHash());
        
        if (connection) {
            // System.out.println("Connection match!!!!!!!!!!!!!!!!!!");
            latest_block = block;
            Blockchain.put(Help.HashToStr(block.getHash()), block);
            BlockPool.put(Help.HashToStr(block.getHash()), block);
            UTXOPool backup = new UTXOPool(utxos);
            ArrayList<Block> Blocks = new ArrayList<>();
            Blocks.add(block);
            Pair<String, Integer> key = new Pair<String,Integer>(Help.HashToStr(block.getHash()), block.getHeight());
            Pair<ArrayList<Block>,UTXOPool> pair = new Pair<ArrayList<Block>,UTXOPool>(Blocks,backup);
            branchPoints.put(key,pair);
            Chain.add(block);
            // removeEntriesWithIntegerSmallerThan();
            // this.height++;
            return true;
        }
        else{
            // System.out.println("Connection not match??????????????");
            return false;
        }

    }

    public void setDifficyly(int i){
        this.difficulty=i;
    }

    public int getDifficyly(){
        return this.difficulty;
    }

    public void increaseMilestone(){
        this.milestone+=1000;
    }

    public int getMilestone(){
        return this.milestone;
    }

    public ArrayList<String> extractHashes() {
        ArrayList<String> hashes = new ArrayList<>();
        ArrayList<Block> blocks = new ArrayList<>(getChain());
        for (Block block : blocks) {
            hashes.add(Help.HashToStr(block.getHash()));
        }
        return hashes;
    }

    public void addMap(Block block, byte[] key){
        Blockchain.put(Help.HashToStr(key), block);
        Chain.add(block);
    }
                
    public Pair<ArrayList<Block>,UTXOPool> checkBranch(Block block){
        String pre = Help.HashToStr(block.getPrevHash());
        int h = block.getHeight()-1;
        Pair<String, Integer> Pre_pair = new Pair<String,Integer>(pre, h);
        Pair<ArrayList<Block>,UTXOPool> r = this.branchPoints.get(Pre_pair);                                               //Form the possible branch point
        return r;  

    }

    public int addBranch(Block block, ArrayList<UTXO> p){
        String pre = Help.HashToStr(block.getPrevHash());
        int h = block.getHeight()-1;
        Pair<String, Integer> Pre_pair = new Pair<String,Integer>(pre, h);
        Pair<ArrayList<Block>, UTXOPool> r = this.branchPoints.remove(Pre_pair);

        ArrayList<Block> originCopy = new ArrayList<>(r.getKey());
        UTXOPool origPool = new UTXOPool(r.getValue());
        Pair<ArrayList<Block>, UTXOPool> or = new Pair<ArrayList<Block>, UTXOPool>(originCopy, origPool);
        this.branchPoints.put(Pre_pair, or);


        r.getKey().add(block);
        BlockPool.put(Help.HashToStr(block.getHash()), block);
        // r.getValue().addAllUtxos(block);
        r.getValue().after_cleaning(block, p);
        
        
        Pair<String, Integer> pair = new Pair<String,Integer>(Help.HashToStr(block.getHash()), block.getHeight());
        this.branchPoints.put(pair, r);

        return h+1;

    }


    public boolean checkLonger(int h){
        int diff = getHeight()-h;
        if (diff <= -1){
            return true;
        }
        else {
            return false;
        }
    }


    public static List<String> convertBlockListToHashList(List<Block> blockList) {
        List<String> stringList = new ArrayList<>();

        // Iterate over the list of Block objects
        for (Block block : blockList) {
            // Extract the relevant information (e.g., hash) and add it to the list
            stringList.add(Help.HashToStr(block.getHash()));
        }

        return stringList;
    }



    public int getHeight(){
        return latest_block.getHeight();
    }

    public boolean ChainValidation(){

        Block current = getLast();

        if (Help.Genesis_hash.equals(Help.HashToStr(current.getHash()))){
                
                return true;
        }
        boolean reach = false;
        while (reach==false) {
            Block parent = getBlock(current.getPrevHash());
            
            

            if (parent == null){
                System.out.println("checking "+Help.HashToStr(current.getHash()));
                System.out.println("It's parent is "+Help.HashToStr(current.getPrevHash()));
                
                return false;
            }
            if (Help.Genesis_hash.equals(Help.HashToStr(parent.getHash()))){
                
                return true;
            }
            else{
                
                current = parent;
                
            }
        }
        return false;
    }

    public ArrayList<Block> getChain(){
        return this.Chain;
    }

    public HashMap<String, Block> getMap(){
        return this.Blockchain;
    }
    
    public byte[] getTarget(){
        return latest_block.getHash();
    }

    public Block getLast(){
        return latest_block;
    }

    public ArrayList<Block> getLastN(int n){
        int size = Chain.size();
        
        // Ensure that n is not greater than the size of the list
        if (n >= size) {
            return new ArrayList<Block>(Chain);
        }

        int startIndex = size - n;
        return (ArrayList<Block>) Chain.subList(startIndex, size);
    }

    public void setLast(Block b){
        this.latest_block = b;
    }

    public Block getBlock(byte[] hash){
        return Blockchain.get(Help.HashToStr(hash));
    }

    public UTXOPool getUtxoPool(){
        return this.utxos;
    }
    
    public void removeBlock(byte[] hash){
        Blockchain.remove(Help.HashToStr(hash));
        // this.height--;
    }

    public void showBlock(){
        this.Blockchain.forEach((key, value) -> System.out.println(key));
    }

    public void showBlockOrdered(){
        
        for (Block b: this.Chain){
            System.out.println(b.getHeight()+": "+Help.HashToStr(b.getHash()));
        }
    }

    public String getBlockHashOrdered(){
        String a = "";
        for (Block b: this.Chain){
            a = a + "<html><p>"+ b.getHeight()+": "+ Help.HashToStr(b.getHash()) + "<br/>" + "P: " + Help.HashToStr(b.getPrevHash())+ "<br/>"+ "Creation time: "+b.set_time().toString()+ "<br/>"+ "Nonce: "+Integer.toString(b.getNonce()) +"<br/>"+"<br/>";
            // System.out.println(b.getHeight()+": "+Help.HashToStr(b.getPrevHash()));
        }
        return a;
    }

    public HashMap<Pair<String, Integer>, Pair<ArrayList<Block>, UTXOPool>> getBranchMap(){
        return this.branchPoints;
    }

    public void setUTXO(UTXOPool BM){
       this.utxos = new UTXOPool(BM);
    }

    public HashMap<String, Block> getBlockPool(){
        return this.BlockPool;
    }
}
