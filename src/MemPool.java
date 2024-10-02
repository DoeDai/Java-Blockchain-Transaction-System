import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;




public class MemPool implements Serializable{
    
    private HashMap<String, Transaction> pool = new HashMap<>();

    private  ArrayList<Transaction> used = new ArrayList<>();

    private HashMap<String, Transaction> seen = new HashMap<>();

    private int size;

    public MemPool(){
       
        this.pool = new HashMap<>();
        this.used = new ArrayList<>();
        this.seen = new HashMap<>();
        this.size = 0;
    }

    public MemPool(HashMap<String, Transaction> p){
       
        this.pool = new HashMap<>(p);
        this.size = this.pool.size();
    }

    public ArrayList<Transaction> getHalfTransactions() {
        ArrayList<Transaction> halfTransactions = new ArrayList<>();

        int count = 0;
        int halfSize = pool.size() / 2;
        Iterator<Map.Entry<String, Transaction>> iterator = pool.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Transaction> entry = iterator.next();
            if (count >= halfSize) {
                break;
            }
            halfTransactions.add(entry.getValue());
            count++;
        }

        count=0;
        ArrayList<Transaction> p = this.used;
        halfSize = p.size() / 2;
        for(Transaction tx: p){
            halfTransactions.add(tx);
            count++;
            if (count >= halfSize) {
                break;
            }
        }
        System.out.print("Share: ");
        System.out.println(halfTransactions.size());

        return halfTransactions;
    }

    public ArrayList<Transaction> getAllTransactions() {
        ArrayList<Transaction> halfTransactions = new ArrayList<>();

        
        Iterator<Map.Entry<String, Transaction>> iterator = pool.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Transaction> entry = iterator.next();
            halfTransactions.add(entry.getValue());
        }

        return halfTransactions;
    }


    public void addTransactionsToMap(ArrayList<Transaction> list) {
        for (Transaction transaction : list) {
            String key = Help.HashToStr(transaction.getHash());
            pool.put(key, transaction);
            seen.put(key, transaction);
        }
    }

    public void add(Transaction tx){
       this.pool.put(Help.HashToStr(tx.getHash()), tx);
       this.seen.put(Help.HashToStr(tx.getHash()), tx);
       this.size = pool.size();

    }

    public Transaction remove(Transaction tx){
        Transaction removed= this.pool.remove(Help.HashToStr(tx.getHash()));
        this.size = pool.size();
        return removed;
    }

    public Transaction remove(String tx){
        Transaction removed= this.pool.remove(tx);
        this.size = pool.size();
        return removed;
    }

    public int getSize(){
        return this.size;
    }

    public void clearRecord(){
        this.used.clear();
    }

    public ArrayList<Transaction> getUsed(){
        return this.used;
    }

    public void clearUsed(){
        this.used.clear();
    }

    public void addUsed(Transaction tx){
        this.used.add(tx);
    }

    public boolean containUsed(Transaction tx){
        return this.used.contains(tx);
    }

    public boolean containUnused(Transaction tx){
        return this.pool.containsKey(Help.HashToStr(tx.getHash()));
    }

    public boolean SeenBefore(Transaction tx){
        return this.seen.containsKey(Help.HashToStr(tx.getHash()));
    }

    public Transaction getTransaction(String tx){
        Transaction got= this.pool.get(tx);
        return got;
    }

    public Transaction getTransaction(Transaction tx){
        Transaction got= this.pool.get(Help.HashToStr(tx.getHash()));
        return got;
    }

    public ArrayList<Transaction> getTransactions(){
        int n = 5;

        ArrayList<Transaction> got= new ArrayList<>();
        int count = 0;
        for (String key : this.pool.keySet()) {
            Transaction removed = this.pool.remove(key);
            got.add(removed);
            this.used.add(removed);
            count++;
            if (count >= n){
                break;
            }
        }
        return got;
    }

    public ArrayList<Transaction> getbestTransactions(UTXOPool utxoPool){
        ArrayList<Transaction> all = getAllTransactions();

        Collections.sort(all, new Comparator<Transaction>() {
            @Override
            public int compare(Transaction t1, Transaction t2) {
                ArrayList<Transaction.Input> inputs1 = t1.getInputs();
                ArrayList<Transaction.Input> inputs2 = t2.getInputs();
                Double V1 = 0.0;
                Double V2 = 0.0;
                for (int i = 0; i < inputs1.size(); i++){

                    Transaction.Input input = inputs1.get(i);
                    UTXO utxo = new UTXO(input.getPreHash(), input.getIndex());
                    Transaction.Output out = utxoPool.getTxOutput(utxo);
                    if (out == null){
                        V1 = -99.99;
                        break;
                    }
                    V1+=out.getValue();

                }
                for (int i = 0; i < inputs2.size(); i++){

                    Transaction.Input input = inputs2.get(i);
                    UTXO utxo = new UTXO(input.getPreHash(), input.getIndex());
                    Transaction.Output out = utxoPool.getTxOutput(utxo);
                    if (out == null){
                        V2 = -99.99;
                        break;
                    }
                    V2+=out.getValue();

                }
                V1 = t1.getTotal()-V1;
                V2 = t2.getTotal()-V2;

                return Double.compare(V1, V2);
            }
        });


        int n = 5;

        ArrayList<Transaction> got= new ArrayList<>();
        int count = 0;
        
        for (Transaction tx : all){
            String key = Help.HashToStr(tx.getHash());
            Transaction removed = this.pool.remove(key);
            got.add(removed);
            this.used.add(removed);
            count++;
            if (count >= n){
                break;
            }
        }

        return got;
    }
}
