import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import javafx.util.Pair;

public class UTXOPool implements Serializable{


    private HashMap<UTXO, Transaction.Output> map;
    private HashMap<String, ArrayList<Pair<UTXO, Transaction.Output>>> used;


    public UTXOPool() {
        map = new HashMap<UTXO, Transaction.Output>();
        used = new HashMap<String, ArrayList<Pair<UTXO, Transaction.Output>>>();
        
    }

    
    public UTXOPool(UTXOPool uPool) {
        map = new HashMap<UTXO, Transaction.Output>(uPool.getMap());
        used = new HashMap<String, ArrayList<Pair<UTXO, Transaction.Output>>>(uPool.getUsed());
    }

    
    public void addUTXO(UTXO utxo, Transaction.Output txOut) {
        map.put(utxo, txOut);
    }

    
    public Transaction.Output removeUTXO(UTXO utxo, String hash) {
        Transaction.Output value = map.remove(utxo);
        ArrayList<Pair<UTXO, Transaction.Output>> list = this.used.get(hash);
        if(list == null){
            list = new ArrayList<Pair<UTXO, Transaction.Output>>();
            if (value != null){
                Pair<UTXO, Transaction.Output> p = new Pair<UTXO,Transaction.Output>(utxo, value);
                list.add(p);
                used.put(hash, list);
            }
            
        } else{
            if (value != null){
                Pair<UTXO, Transaction.Output> p = new Pair<UTXO,Transaction.Output>(utxo, value);
                list.add(p);                // used.put(hash, list);
                used.put(hash, list);
            }
        }
        return value;
    }

    public ArrayList<Pair<UTXO, Transaction.Output>> rewine(String hash) {
        ArrayList<Pair<UTXO, Transaction.Output>> values = used.remove(hash);
        if(values == null){
            values = new ArrayList<>();
            return values;
        }
        for (Pair<UTXO, Transaction.Output> value:values){
            if (value !=null){
                UTXO utxo = value.getKey();
                Transaction.Output output = value.getValue();
                map.put(utxo, output);
            }
        }

        return values;
    }

    public Transaction.Output getTxOutput(UTXO ut) {
        return map.get(ut);
    }

  
    public boolean contains(UTXO utxo) {
        return map.containsKey(utxo);
    }

   
    public ArrayList<UTXO> getAllUTXO() {
        Set<UTXO> setUTXO = map.keySet();
        ArrayList<UTXO> allUTXO = new ArrayList<UTXO>();
        for (UTXO ut : setUTXO) {
            allUTXO.add(ut);
        }
        return allUTXO;
    }

    public HashMap<UTXO, Transaction.Output> getMap() {
    
        return this.map;
    }

    public HashMap<String, ArrayList<Pair<UTXO, Transaction.Output>>> getUsed() {
    
        return this.used;
    }

    public synchronized void addAllUtxos(Block block){

        for (Transaction tx:block.geTransactions()){
            ArrayList<Transaction.Output> outputs = tx.getOututs();
            for (Transaction.Output output: outputs){
                UTXO unspent = new UTXO(tx.getHash(), outputs.indexOf(output));
                this.addUTXO(unspent, output);
            }
        }
    }

    public synchronized void after_cleaning(Block block, ArrayList<UTXO> pending){
        
        // System.out.println("block added");
        addAllUtxos(block);
        for (UTXO tx: pending){
            
            Transaction.Output a =this.removeUTXO(tx, Help.HashToStr(block.getHash()));
            if (a != null){
                System.out.println("Spents removed!!!!!!!!!!!");
            }
            
        }
    }
}
