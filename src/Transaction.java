import java.io.Serializable;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.security.PrivateKey;
// import java.security.MessageDigest;
// import java.security.NoSuchAlgorithmException;


public class Transaction implements Serializable{

       
    private byte[] hash;
    private ArrayList<Input> inputs;
    private ArrayList<Output> outputs;
    private int num_in;
    private int num_out;





    public class Input implements Serializable{
        
        public byte[] prevTx;
        
        public int Index;
       
        public byte[] signature;

        public byte[] address;
        
        


        public Input(byte[] prevTx, int index, byte[] address) {
            if (prevTx == null)
                this.prevTx = null;
            else
                this.prevTx = Arrays.copyOf(prevTx, prevTx.length);
            this.Index = index;
            
            this.address = Arrays.copyOf(address, address.length);
        }

        public void addSignature(byte[] sig) {
            if (sig == null)
                signature = null;
            else
                signature = Arrays.copyOf(sig, sig.length);
        }

        public byte[] toByte(){
            String Svalue = Integer.toString(Index);
            byte[] Bvalue = Svalue.getBytes();
            
            return Help.Combine3Byte(prevTx, Bvalue, address);
        }

        public byte[] getPreHash(){
            return this.prevTx;
        }

        public int getIndex(){
            return this.Index;
        }

        public byte[] getSig(){
            return this.signature;
        }

        public byte[] getAddress(){
            return this.address;
        }

       
    }


    public class Output implements Serializable{
        
        public double value;
        
        public byte[] address;

        public String scriptType;


        public Output(double v, byte[] addr) {
            value = v;

            address = Arrays.copyOf(addr, addr.length);

            scriptType = "OP_DUP OP_HASH " + Help.HashToStr(addr) + " OP_EQUAL OP_SIG";
        }

        public byte[] toByte(){
            String Svalue = Double.toString(value);
            byte[] Bvalue = Svalue.getBytes();
           
            return Help.Combine2Byte(Bvalue,address);
        }

        public double getValue(){
            return this.value;
        }

        public byte[] getAddress(){
            return this.address;
        }

        public String getScript(){
            return this.scriptType;
        }


    }



    public Transaction() {
        inputs = new ArrayList<Input>();
        outputs = new ArrayList<Output>();
    }

    public byte[] TransactionToSigh(int index){

        Input input = this.inputs.get(index);
        byte[] raw = input.toByte();
        for (Output output: this.outputs){
            raw = Help.Combine2Byte(raw, output.toByte());
        }
        return raw;
    }

    public double getTotal(){
        double total = 0;
        for (Output o: outputs){
            total=total+o.getValue();
        }
        return total;
    }

    public void AddInput(byte[] tx, int index, byte[] key) {
        Input input = new Input(tx, index, key);
        inputs.add(input);
        num_in++;
    }

    public void removeInput(int index) {
        inputs.remove(index);
         num_in--;
    }

    // public void AddOutput(double value, PublicKey address) {
    //     Output output = new Output(value, address);
    //     outputs.add(output);
    //      num_out++;
    // }

    public void AddOutput(double value, byte[] address) {
        Output output = new Output(value, address);
        outputs.add(output);
        num_out++;
    }

    public void Hash() {
        ArrayList<byte[]> hashs = new ArrayList<>();

        for (Input input: inputs){
            hashs.add(input.toByte());
        }

        for (Output output: outputs){
            hashs.add(output.toByte());
        }

        int totalLength = 0;
        for (byte[] byteArray : hashs) {
            totalLength += byteArray.length;
        }

        byte[] allByteArray = new byte[totalLength];
        ByteBuffer buff = ByteBuffer.wrap(allByteArray);
        
        for (byte[] byteArray : hashs) {
            buff.put(byteArray);
        }

        this.hash = Help.generateHash(buff.array());
    }

    
    public byte[] getHash(){
        return this.hash;
    }

    public byte[] getPreHash(int index){
        if (index < inputs.size()){
            return inputs.get(index).getPreHash();
        }
        else{
            return null;
        }
        
    }

    public ArrayList<Input> getInputs(){
        return this.inputs;
        
    }

    public Input getInput(int index){
        return this.inputs.get(index);
        
    }


    public ArrayList<Output> getOututs(){
        return this.outputs;
        
    }

    public Output getOutput(int index){
        return this.outputs.get(index);
        
    }

    public byte[] GetSig(int index){
        return inputs.get(index).signature;
    }

    public void AddSig(int index, PrivateKey pvk){
        
        AddSig(index, Help.getSig(this.TransactionToSigh(index), pvk));

    }

    public void AddSig(int index, byte[] sig){
        inputs.get(index).addSignature(sig);
    }

    public int getNumIn(){
        return this.num_in;
    }

    public int getNumOut(){
        return this.num_out;
    }


    
}

