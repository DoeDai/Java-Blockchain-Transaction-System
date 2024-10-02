import java.io.Serializable;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;


public class Block implements Serializable{

    private byte[] hash;
    private byte[] previousHash;
    private byte[] root;
    private int height;
    private int nonce;
    private HashMap<String, Transaction> transactions;
    private ArrayList<Transaction> OrderOfTxs;
    private Timestamp timestamp;


    public Block(byte[] previousHash, int height, ArrayList<Transaction> Txs, byte[] recevier, double fee) {

        this.OrderOfTxs = new ArrayList<Transaction>(Txs);
        this.transactions = new HashMap<>();
        this.timestamp = new Timestamp(System.currentTimeMillis());

        byte[] cb = addCoinBase(height, "null", Help.generateHash(recevier), fee);
        ArrayList<byte[]> TxHashes= new ArrayList<>();
        TxHashes.add(cb);
        
        for (Transaction tx:Txs){
            TxHashes.add(tx.getHash());
        }
        
        MerkleTree tree = new MerkleTree(TxHashes);
        
        
        this.root = tree.getRoot();
        
        this.previousHash = previousHash;
        this.height = height;
        this.nonce = Help.generateRandom();
        this.hash = BlockHashing();
        
        for (Transaction tx: Txs){
            this.transactions.put(Help.HashToStr(tx.getHash()), tx);    
        }
    }

    public Block(byte[] previousHash, int height, ArrayList<Transaction> Txs, int nonce) {
        this.transactions = new HashMap<>();

        this.OrderOfTxs = new ArrayList<Transaction>(Txs);
        
        ArrayList<byte[]> TxHashes= new ArrayList<>();

        for (Transaction tx:Txs){
            TxHashes.add(tx.getHash());
        }

        MerkleTree tree = new MerkleTree(TxHashes);
        
        
        this.root = tree.getRoot();
        
        this.previousHash = previousHash;
        this.height = height;
        this.nonce = nonce;
        this.hash = BlockHashing();
        
        for (Transaction tx: Txs){
            this.transactions.put(Help.HashToStr(tx.getHash()), tx);    
        }
    }

    public byte[] BlockHashing() {
        
        String dataToHash;
        // System .out.println("//////////////////");
        // System .out.println(Help.HashToStr(previousHash));
        // System .out.println(timeStamp);
        // System .out.println(nonce);
        // System .out.println(Help.HashToStr(root));
        // System .out.println("//////////////////");
        dataToHash = Help.HashToStr(previousHash) 
                    + Integer.toString(height) 
                    + Integer.toString(nonce) 
                    + Help.HashToStr(root);
    
        byte[] result = Help.generateHash(dataToHash);
        this.hash = result;
        return result;
    }

    public byte[] addCoinBase(long height, String data, byte[] recevier, double fee){
        
        Transaction cb = new Transaction();
        byte[] coin_data= (Long.toString(height) + data + Help.generateRandom()).getBytes();
        cb.AddInput(Help.GPH, -1, coin_data);
        
        cb.getInput(0).addSignature(coin_data);
        cb.AddOutput(Help.calculateReward(height, Help.reward) + fee, recevier);
        cb.Hash();
        this.transactions.put(Help.HashToStr(cb.getHash()), cb);
        this.OrderOfTxs.add(cb);
        

        return cb.getHash();
    }

    public void change_nonce(){

        this.nonce = Help.generateRandom();

    }

    public void set_time(Timestamp time){
        this.timestamp = time;
    }

    public Timestamp set_time(){
        return timestamp;
    }

    public void setTimestamp(int year, int month, int day) {
        timestamp = Timestamp.valueOf(String.format("%d-%02d-%02d 00:00:00", year, month, day));
    }
    
    public void set_nonce(int i){

        this.nonce = i;

    }

    public boolean check_validation(int difficulty){
        String string_hash = Help.HashToStr(hash);
        String target = "";
        for (int i = 0; i<difficulty; i++){
            target = target+"0";
        }
        return string_hash.startsWith(target);
    }

    public void output(){

        System.out.println(hash);

    }

    public byte[] getPrevHash(){
        return previousHash;
    }

    public void setPrevHash(){
        this.previousHash= Help.GPH;
    }

    public byte[] getHash(){
        return hash;
    }

    public void setHash(){
        this.hash= Help.GPH;
    }

    public byte[] getData(){
        return root;
    }

    public int getNonce(){
        return nonce;
    }

    public byte[] getRoot(){
        return root;
    }

    public int getHeight(){
        return this.height;
    }
    
    public Transaction getTransaction(byte[] hash){

        return transactions.get(Help.HashToStr(hash));

    }

    public boolean containTx(byte[] hash){
        return transactions.containsKey(Help.HashToStr(hash));
    }

    public byte[] getReward(){
        return OrderOfTxs.get(OrderOfTxs.size()-1).getHash();
    }

    public void showTxs(){
        this.transactions.forEach((key, value) -> System.out.println(key));
    }

    public ArrayList<Transaction> geTransactions(){
        return this.OrderOfTxs;
    }
 
}
