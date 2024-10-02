import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javafx.util.Pair;


// Peer class for sending and receiving messages
public class SimplePeer {
    public int port;
    private String peerName;
    public HashMap<Socket,ObjectOutputStream> servers;
    private ArrayList<Socket> sockets;
    private HashMap<Socket, Integer> serverPortsMap;
    private Thread MiningTread;
    public Fullchain chain;
    public Node user;
    private BlockingQueue<Block> exChannel;
    

    public SimplePeer(int port, String peerName, String file1, String file2) {
        this.port = port;
        this.peerName = peerName;
        FileInputStream fileIn=null;
        if (Help.conserved.contains(port)){
            
            try{
                fileIn = new FileInputStream("User.ser");
                
            }
            catch(FileNotFoundException e){
                
                try{
                  
                  this.chain=new Fullchain();
                  this.user = new Node(this.chain, file1, file2);
                  
                    FileOutputStream fileOutputStream = new FileOutputStream("User.ser");
                    ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);
                    //Writing the Dog object 
                    objectOutputStream.writeObject(this.user);
                    //Close the ObjectOutputStream
                    objectOutputStream.close();
                    fileIn = new FileInputStream("User.ser");
                }catch(IOException a){
                    a.printStackTrace();
                }
        
            }

            try {
                ObjectInputStream objectInputStream = new ObjectInputStream(fileIn);
                this.user = (Node) objectInputStream.readObject();
                // System.out.println(Help.KeyToStr(user2.getRawPK()));
            }catch (Exception e){
                e.printStackTrace();
            }
            

            
            int h = user.getChain().getHeight();
            this.chain = null;
            for (int i : Help.conserved){
                if(i==port){
                    continue;
                }
                Fullchain c = requestChain(i);
                if (c!=null && c.getHeight()>h){
                    user.setChain(c);
                }
            }
            
        }else{
            int h = -1;
            this.chain = null;
            for (int i : Help.conserved){
                Fullchain c = requestChain(i);
                if (c!=null && c.getHeight()>h){
                    this.chain = c;
                }
                this.user = new Node(this.chain, file1, file2);
            }
            if (this.chain==null){
                this.chain=new Fullchain();
                this.user = new Node(this.chain, file1, file2);
            }
        }
        
        // this.user = new Node(chain, file1, file2);
        this.servers = new HashMap<Socket,ObjectOutputStream>();
        this.sockets = new ArrayList<>();
        this.serverPortsMap = new HashMap<>();
        this.exChannel = new LinkedBlockingQueue<>(1);
        MiningTread = new Thread(){
            public void run(){
                Block packaged;
                ArrayList<Transaction> list=null;
                while (true){
                    user.getChain().showBlockOrdered();
                    // System.out.println(Help.HashToStr(user.getChain().getLast().getHash()));
                    boolean chain_validation = user.ChainValidation();
                    if (chain_validation == false){
                        System.out.println("Chain invalid, requesting new...");
                        int height = -1;
                        chain = null;
                        for (int i : Help.conserved){
                            Fullchain c = requestChain(i);
                            if (c!=null && c.getHeight()>height){
                                chain = c;
                                user.setChain(c);
                                break;
                            }

                        }
                        if (chain==null){
                            chain=new Fullchain();
                            user.setChain(chain);

                        }
                        
                    }
                    
                    boolean receive = false;
                    user.resetFee();
                    packaged = null;
                    if (user.getChain().getHeight()>1 && user.getChain().getHeight() % user.getChain().getMilestone() == 0) {
                        Help.processDifficulity(user.getChain());
                        user.getChain().increaseMilestone();
                    }
                    System.out.println("Difficulity: "+user.getChain().getDifficyly());
                    System.out.println("Mining!");
                    try{
                        
                        list= user.getbestTransactions(user.getUtxoPool());
                        packaged = user.packaging(list);
                        if (packaged == null){
                            continue;
                        }
                        packaged = Miner.Mining(packaged, user.getChain().getDifficyly());
                    }
                    catch (InterruptedException e){
                        if (list!=null){
                            for (Transaction tx: list){
                                user.getMemPool().add(tx);
                                // System.out.println("ADDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDDD");
                            }
                        }
                        
                        packaged = null;                                                //fetch block
                        try {
                            packaged = exChannel.take();
                        } catch (InterruptedException e1) {
                            System.out.println("ignore");
                        }

                        if (packaged == null){
                            user.pending.clear();
                            continue;
                        }
                        else{
                            user.pending.clear();
                        }

                        System.out.println("T receive new block: "+ Help.HashToStr(packaged.getHash()));

                        
                        boolean v = user.verifyBlockConnection(packaged);
                        if (v==true){                                                   //can use the block directly
                            boolean validation = user.verifyBlock(packaged);            //verify the txs, add pending
                            if (validation == false){
                                continue;                                               //the received block is invalid, restart mining
                            }
                            receive = true;
                            System.out.println("can use the received block directly");

                        }
                        else {      
                            System.out.println("can't use the received block directly");                        //can't use the block directly on the current longest chain
                            Pair<ArrayList<Block>,UTXOPool> b = user.getChain().checkBranch(packaged);          //check if it fit any branch
                            if (b != null){                                                                     //it fit one of the branches
                                boolean validation = user.verifyBlockOnBranch(packaged,b);
                                if (validation){
                                    int h = user.getChain().addBranch(packaged, user.pending);
                                    System.out.println("after add branch");
                                    boolean longer = user.getChain().checkLonger(h);
                                    if (longer){
                                        System.out.println("Start switch due to longer chain");  
                                        Pair<ArrayList<Block>, UTXOPool> blocks = user.getChain().getBranchMap().get(new Pair<>(Help.HashToStr(packaged.getHash()), packaged.getHeight()));
                                        for(Block bs:blocks.getKey()){
                                            System.out.println("P: "+Help.HashToStr(bs.getPrevHash()));
                                            System.out.println(Integer.toString(bs.getHeight())+": "+Help.HashToStr(bs.getHash()));  
                                        }
                                        user.switchBranch(blocks.getKey(), blocks.getValue());
                                        System.out.println("end switch!!!!!!!!!!!");
                                    }
                                }

                                else{
                                    packaged=null;
                                    user.pending.clear();
                                    user.setRecevingState(false);
                                    continue;
                                }
                            } else if(packaged.getHeight()<=user.getChain().getHeight()+1){       //it could be invalid
                                packaged=null;
                                user.pending.clear();
                                user.setRecevingState(false);
                                continue;
                            } else{                                                     //it could belong a heavier chain
                                System.out.println("it could belong a heavier chain");
                                ArrayList<String> hashes = user.getChain().extractHashes();
                                String msg = combineStrings(Help.HashToStr(packaged.getPrevHash()), hashes);
                                System.out.println("requesting");
                                ArrayList<Triplet<Integer,ArrayList<Block>,UTXOPool>> Tris = requestChainsFromPorts(msg);
                                System.out.println("got tris");
                                Tris = user.filterTripletsByValue(Tris);
                                if (Tris.size()==0){
                                    System.out.println("size is 0");
                                    user.pending.clear();
                                    continue;
                                } 
                                else{
                                    System.out.println("switching");
                                    Tris = user.getTripletsWithLongestBlocksList(Tris);
                                    Triplet<Integer,ArrayList<Block>,UTXOPool> tri = Tris.get(0);
                                    ArrayList<Block> blocks = tri.getSecond();
                                    Block head = blocks.get(0);
                                    byte[] org = head.getPrevHash();
                                    ArrayList<Block> removes = user.removeBlocks(Help.HashToStr(org));
                                    String branchHash = Help.HashToStr(removes.get(removes.size()-1).getHash());
                                    int h = removes.get(removes.size()-1).getHeight();
                                    Pair<String, Integer> p = new Pair<String,Integer>(branchHash, h);
                                    Pair<ArrayList<Block>, UTXOPool> value = new Pair<ArrayList<Block>,UTXOPool>(removes, user.getChain().getUtxoPool());
                                    user.getChain().getBranchMap().put(p, value);
                                    System.out.println("adding");
                                    boolean addresult = true;
                                    for (Block addingblock: blocks){
                                        addresult = user.addBlock(addingblock);
                                    }
                                    user.getChain().setUTXO(tri.getThird());
                                    if (addresult==false){
                                        int height = -1;
                                        chain = null;
                                        for (int i : Help.conserved){
                                            Fullchain c = requestChain(i);
                                            if (c!=null && c.getHeight()>height){
                                                chain = c;
                                                user.setChain(c);
                                                break;
                                            }

                                        }
                                        if (chain==null){
                                            chain=new Fullchain();
                                            user.setChain(chain);

                                        }
                                    }

                                }
                            }
                            user.setRecevingState(false);
                            user.pending.clear();
                            System.out.println("Sending block...");
                            sendMessage(packaged);
                            // System.out.println("Sent");
                            continue;
                        }
                        
                        
                    }

                    if(packaged!=null){
                        System.out.println("Result: "+ Help.HashToStr(packaged.getHash()));
                        user.addBlock(packaged);
                        // System.out.println("cleaning");
                        user.after_cleaning(packaged);
                        user.getChain().removeEntriesWithIntegerSmallerThan();
                        // System.out.println("Done! Block hash: "+Help.HashToStr(packaged.getHash()));
                        if (receive == false){
                            System.out.println("Sending block...");
                            sendMessage(packaged);
                            // System.out.println("Sent");
                        }
                        user.setRecevingState(false);
                        // if (user.getChain().getHeight()>100){
                        //     user.getChain().showBlockOrdered();
                        //     System.out.println(Help.KeyToStr(user.getPK().getEncoded()));
                        //     break;
                        // }
                        
                        
                    }
                }
            }
        };
    }

    public void startPeriodicTask() {
        // Create a ScheduledExecutorService with a single thread
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

        // Define the task to be executed
        Runnable task = () -> {
            // System.out.println("Asking address.........");
            ArrayList<Integer> adds = requestAddressFromPorts();
            ArrayList<Integer> own_adds = getAllAddress();
            ArrayList<Integer> targets = findDifference(own_adds,adds);
            
            for (Integer i: targets){
                addSocket(i);
            }
            System.out.print("New address got: ");
            System.out.println(targets);
            
        };

        
        scheduler.scheduleAtFixedRate(task, 0, 600, TimeUnit.SECONDS);
    }

    public void startPeriodicTask2() {
        
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

       
        Runnable task = () -> {
            // System.out.println("Asking txs.........");
            ArrayList<Transaction> adds = requestTXsFromPorts();
            Iterator<Transaction> iterator = adds.iterator();
            while (iterator.hasNext()) {
                Transaction transaction = iterator.next();
                if (user.getMemPool().SeenBefore(transaction)) {
                    iterator.remove();
                }
            }
            user.getMemPool().addTransactionsToMap(adds);
            System.out.println("New transactions got: "+ Integer.toString(adds.size()));
           
        };

        scheduler.scheduleAtFixedRate(task, 0, 60, TimeUnit.SECONDS);
    }

    public void startPeriodicTask3() {
        
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

       
        Runnable task = () -> {
            user.getMemPool().clearRecord();
           
        };

        scheduler.scheduleAtFixedRate(task, 0, 24, TimeUnit.HOURS);
    }

    public void startPeriodicTask4() {
        
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

       
        Runnable task = () -> {
            ArrayList<Integer> portNumbers = new ArrayList<>(this.serverPortsMap.values());
            if(portNumbers.size()==0){
                for (int x:Help.conserved){
                    addSocket(x);
                }
            }
           
        };

        scheduler.scheduleAtFixedRate(task, 0, 10, TimeUnit.SECONDS);
    }
    

    public void keepActive() {
        // Create a ScheduledExecutorService with a single thread
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

        // Define the task to be executed
        Runnable task = () -> {
            sendActivation();
        };

        // Schedule the task to run every 10 minutes with an initial delay of 0 minutes
        scheduler.scheduleAtFixedRate(task, 0, 30, TimeUnit.SECONDS);
    }

    public ArrayList<Integer> findDifference(List<Integer> a, List<Integer> b) {
        ArrayList<Integer> difference = new ArrayList<>();

        for (Integer elementB : b) {
            if (!a.contains(elementB)) {
                if (this.port != elementB){
                    difference.add(elementB);
                }
            }
        }
        return difference;
    }

    public static Triplet<String, ArrayList<Block>, Fullchain> findTripletWithHighestFullchain(ArrayList<Triplet<String, ArrayList<Block>, Fullchain>> triplets) {
        Triplet<String, ArrayList<Block>, Fullchain> resultTriplet = null;
        int highestHeight = Integer.MIN_VALUE;

        for (Triplet<String, ArrayList<Block>, Fullchain> triplet : triplets) {
            Fullchain currentFullchain = triplet.getThird();
            if (currentFullchain != null) {
                int currentHeight = currentFullchain.getHeight();
                if (currentHeight > highestHeight) {
                    highestHeight = currentHeight;
                    resultTriplet = triplet;
                }
            }
        }

        return resultTriplet;
    }

    public static Triplet<String, ArrayList<Block>, Fullchain> getTripletWithMaxHeight(ArrayList<Triplet<String, ArrayList<Block>, Fullchain>> triplets) {
        Triplet<String, ArrayList<Block>, Fullchain> resultTriplet = null;
        int maxHeight = Integer.MIN_VALUE;

        for (Triplet<String, ArrayList<Block>, Fullchain> triplet : triplets) {
            ArrayList<Block> blockList = triplet.getSecond();

            if (!blockList.isEmpty()) {
                Block lastBlock = blockList.get(blockList.size() - 1);
                int lastBlockHeight = lastBlock.getHeight();

                if (lastBlockHeight > maxHeight) {
                    maxHeight = lastBlockHeight;
                    resultTriplet = triplet;
                }
            }
        }

        return resultTriplet;
    }

    public static String combineStrings(String baseString, ArrayList<String> stringList) {
        StringBuilder combinedString = new StringBuilder(baseString);

        for (String str : stringList) {
            // Append "/" and the current string to the combinedString
            combinedString.append("/").append(str);
        }

        return combinedString.toString();
    }

    public static Pair<String, ArrayList<String>> splitCombinedString(String combinedString) {
        ArrayList<String> stringList = new ArrayList<>();

        String[] parts = combinedString.split("/");
        String baseString = null;
        if (parts.length > 0) {
            // The first part is considered the base string
            baseString = parts[0];
            for (int i = 1; i < parts.length; i++) {
                stringList.add(parts[i]);
            }
        }
        Pair<String, ArrayList<String>> result = new Pair<String,ArrayList<String>>(baseString, stringList);


        return result;
    }

    public static <K, V> boolean containsNullValue(Map<K, V> map) {
        for (V value : map.values()) {
            if (value == null) {
                return true;
            }
        }
        return false;
    }

    public void startServer() {
        new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                System.out.println(peerName + " is waiting for incoming connections on port " + serverSocket.getLocalPort());
                
                while (true) {
                    Socket clientSocket = serverSocket.accept();
                    // System.out.println("Handled by "+ peerName);
                    
                    handleClient(clientSocket);
                }
            } catch (IOException e) {
                System.out.println("Address in use !");
                System.exit(0);

            }
        }).start();
    }

    private void handleClient(Socket clientSocket) {
        new Thread(() -> {
            ObjectInputStream objectInputStream = null;
            try {
                objectInputStream = new ObjectInputStream(clientSocket.getInputStream());
            } catch (IOException e) {
                
                e.printStackTrace();
            }
            while (true){
                // System.out.println("Received int: none");
                try {
                    
                    Object receivedObject = objectInputStream.readObject();

                    if (receivedObject instanceof Block) {
                        if (user.getRecevingState()==true){
                            continue;
                        }
                        else{

                            Block receivedMessage = (Block) receivedObject;
                            if((receivedMessage.check_validation(user.getChain().getDifficyly()))&&(user.getBlockPool().get(Help.HashToStr(receivedMessage.getHash()))==null)&&(receivedMessage.getHeight()+5>=user.getChain().getHeight())){
                                System.out.println(peerName + " received Block: " + Help.HashToStr(receivedMessage.getHash()));
                                try {
                                    if (exChannel == null){
                                        System.out.println("null");
                                    }
                                    boolean offer = exChannel.offer(receivedMessage);
                                    if (offer == true){
                                        System.out.println("Deal");
                                        user.setRecevingState(true);
                                        this.MiningTread.interrupt();
                                        
                                    }else{
                                        System.out.println("don't Deal");
                                    }
                                    
                                } catch (NullPointerException e) {
                                    System.out.println(" Here ");
                                    e.printStackTrace();
                                }
                            }

                        }
                        
                        
                    }
                    else if(receivedObject instanceof Integer){
                        int intValue = (int) receivedObject;
                        if (!this.serverPortsMap.containsValue(intValue)){
                            addSocket(intValue);
                            // clientPortsMap.put(clientSocket, intValue);
                            // System.out.println(clientPortsMap.get(clientSocket));
                        } else{
                            System.out.println("Alredy have it");
                        }
                        // System.out.println(peerName+ " received int: " + intValue);   
                    }
                    else if(receivedObject instanceof String){
                        String command = (String)receivedObject;
                        if (command.equals("Chain")){
                            ObjectOutputStream objectOutputStream = null;
                            try {
                                objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
                            } catch (IOException e) {
                                
                                e.printStackTrace();
                            }
                            Fullchain p = user.getChain();
                            objectOutputStream.writeObject(p);
                            // System.out.println("Height: "+ Integer.toString(p.getHeight()));
                            objectInputStream.close();
                            objectOutputStream.close();
                            break;
                        }
                        else if (startsWithBlock(command)){
                            ObjectOutputStream objectOutputStream = null;
                            try {
                                objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
                            } catch (IOException e) {
                                
                                e.printStackTrace();
                            }
                            String[] separated = splitString(command);
                            Fullchain p = user.getChain();
                            objectOutputStream.writeObject(p.getBlock(Help.StrToHash(separated[1])));
                            // System.out.println("Height: "+ Integer.toString(p.getHeight()));
                            objectInputStream.close();
                            objectOutputStream.close();
                            break;

                        }
                        else if (command.equals("Address")){
                            ArrayList<Integer> addresses = new ArrayList<>(this.getAllAddress());
                            ObjectOutputStream objectOutputStream = null;
                            try {
                                objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
                            } catch (IOException e) {
                                
                                e.printStackTrace();
                            }
                            objectOutputStream.writeObject(addresses);
                            objectInputStream.close();
                            objectOutputStream.close();
                        }
                        else if (command.equals("TXs")){
                            ArrayList<Transaction> txs = new ArrayList<Transaction>(user.getMemPool().getHalfTransactions());
                            ObjectOutputStream objectOutputStream = null;
                            try {
                                objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
                            } catch (IOException e) {
                                
                                e.printStackTrace();
                            }
                            objectOutputStream.writeObject(txs);
                            objectInputStream.close();
                            objectOutputStream.close();
                        }
                        else if(command.equals("Alive")){
                            continue;
                        }
                        else if(isInteger(command)){
                            int i = Integer.parseInt(command);
                            Socket s = removeByValue(i);
                            if (s!=null){
                                this.servers.remove(s);
                                this.sockets.remove(s);
                            }

                        }
                        else{
                            ObjectOutputStream objectOutputStream = null;
                            try {
                                objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
                            } catch (IOException e) {
                                
                                e.printStackTrace();
                            }
                            Pair<String, ArrayList<String>> SAPair = splitCombinedString(command);
                            // ArrayList<String> hashes = extractHashes(command);
                            String target_hash = SAPair.getKey();
                            ArrayList<String> hashesString = SAPair.getValue();
                            Triplet<Integer, ArrayList<Block>, UTXOPool> msg_t = null;
                            ArrayList<Block> blocks = new ArrayList<>();
                            boolean valid1 = check_tail(target_hash);
                            boolean valid2 = check_contain(target_hash);
                            ArrayList<String> ownHashes = user.getChain().extractHashes();
                            if(valid1||valid2){
                                int index = user.findDifference(hashesString, ownHashes);
                                if (index == -1){
                                    msg_t = new Triplet<Integer, ArrayList<Block>, UTXOPool>(index, blocks, user.getChain().getUtxoPool());
                                }else{
                                    blocks = user.getElementsFromIndexToEnd(index);
                                    msg_t = new Triplet<Integer, ArrayList<Block>, UTXOPool>(index, blocks, user.getChain().getUtxoPool());
                                }
                                
                            }
                            else{
                                msg_t = new Triplet<Integer, ArrayList<Block>, UTXOPool>(-1, blocks, user.getChain().getUtxoPool());
                            }

                            objectOutputStream.writeObject(msg_t);
                            objectInputStream.close();
                            objectOutputStream.close();
                            break;

                        }
                        
                    }
                    else if(receivedObject instanceof Transaction){
                        Transaction command = (Transaction)receivedObject;
                        user.addMem(command);
                        System.out.println("Tx: "+ Help.HashToStr(command.getHash()));
                        ObjectOutputStream objectOutputStream = null;
                        try {
                            objectOutputStream = new ObjectOutputStream(clientSocket.getOutputStream());
                        } catch (IOException e) {
                            
                            e.printStackTrace();
                        }
                        
                        objectOutputStream.writeObject("Received");
                        objectInputStream.close();
                        objectOutputStream.close();
                        break;
                    }
                    

                } 
                catch (SocketException e) {
                    try {
                        clientSocket.close();
                        // System.out.println("Disconnected");
                    } catch (IOException e1) {
                        // System.out.println("what?");
                    }

                    break;
                    
                }
                catch (IOException | ClassNotFoundException e) {
                    e.printStackTrace();
                    System.exit(0);
                   

                    // continue;
                    
                }
                
            }
        }).start();
    }

    public static ArrayList<Triplet<String, ArrayList<Block>, Fullchain>> filterTriplets(ArrayList<Triplet<String, ArrayList<Block>, Fullchain>> triplets) {
        ArrayList<Triplet<String, ArrayList<Block>, Fullchain>> result = new ArrayList<>();

        boolean foundNonFullInvalid = false;

        for (Triplet<String, ArrayList<Block>, Fullchain> triplet : triplets) {
            String status = triplet.getFirst();

            if (!status.equals("Full") && !status.equals("Invalid")) {
                result.add(triplet);
                foundNonFullInvalid = true;
            }
        }

        if (!foundNonFullInvalid) {
            for (Triplet<String, ArrayList<Block>, Fullchain> triplet : triplets) {
                String status = triplet.getFirst();

                if (status.equals("Full")) {
                    result.add(triplet);
                    return result; // Return the list with "Full" status and exit
                }
            }
            return null; // Return null if no "Full" status is found
        }

        return result;
    }

    @SuppressWarnings("unchecked")
    public ArrayList<Integer> requestAddressFromPorts() {
        ArrayList<Integer> portNumbers = new ArrayList<>(this.serverPortsMap.values());
        Set<Integer> uniqueIntegers = new HashSet<>();

        for (int portNumber : portNumbers) {
            try (Socket socket = new Socket("localhost", portNumber)) {
                // Send a request to the port
                ObjectOutputStream outStream = new ObjectOutputStream(socket.getOutputStream());

                // Send request (you might want to customize this part based on your server's API)
                outStream.writeObject("Address");
                // Receive the response from the port as ArrayList<Integer>
                ObjectInputStream objectInputStream = new ObjectInputStream(socket.getInputStream());
                ArrayList<Integer> response = (ArrayList<Integer>) objectInputStream.readObject();

                // Add non-duplicate integers to the set
                uniqueIntegers.addAll(response);
            } catch (IOException | ClassNotFoundException e) {
                // Handle exceptions if any (e.g., port not reachable, connection refused)
                System.err.println("Error connecting to port " + portNumber + ": " + e.getMessage());
            }
        }

        // Convert the set to a list to maintain the order
        return new ArrayList<>(uniqueIntegers);
    }

    @SuppressWarnings("unchecked")
    public ArrayList<Transaction> requestTXsFromPorts() {
        ArrayList<Integer> portNumbers = new ArrayList<>(this.serverPortsMap.values());
        ArrayList<Transaction> uniqueIntegers = new ArrayList<Transaction>();

        for (int portNumber : portNumbers) {
            try (Socket socket = new Socket("localhost", portNumber)) {
                // Send a request to the port
                ObjectOutputStream outStream = new ObjectOutputStream(socket.getOutputStream());

                // Send request (you might want to customize this part based on your server's API)
                outStream.writeObject("TXs");
                // Receive the response from the port as ArrayList<Integer>
                ObjectInputStream objectInputStream = new ObjectInputStream(socket.getInputStream());
                ArrayList<Transaction> response = (ArrayList<Transaction>) objectInputStream.readObject();

                // Add non-duplicate integers to the set
                uniqueIntegers.addAll(response);
            } catch (IOException | ClassNotFoundException e) {
                // Handle exceptions if any (e.g., port not reachable, connection refused)
                System.err.println("Error connecting to port " + portNumber + ": " + e.getMessage());
            }
        }

        // Convert the set to a list to maintain the order
        return new ArrayList<Transaction>(uniqueIntegers);
    }

    public ArrayList<Triplet<Integer, ArrayList<Block>, UTXOPool>> requestChainsFromPorts(String hashes) {
        
        ArrayList<Integer> portNumbers = new ArrayList<>(this.serverPortsMap.values());
        ArrayList<Triplet<Integer, ArrayList<Block>, UTXOPool>> resultBlocks = new ArrayList<>();

        for (int port : portNumbers) {
            try (Socket socket = new Socket("localhost", port)) {
                // Create output stream to send request
                ObjectOutputStream outStream = new ObjectOutputStream(socket.getOutputStream());

                // Send request (you might want to customize this part based on your server's API)
                outStream.writeObject(hashes);

                // Create input stream to receive response
                ObjectInputStream inStream = new ObjectInputStream(socket.getInputStream());

                // Receive and add the Block to the result list
                @SuppressWarnings("unchecked")
                Triplet<Integer, ArrayList<Block>, UTXOPool> tri = (Triplet<Integer, ArrayList<Block>, UTXOPool>) inStream.readObject();
                resultBlocks.add(tri);

            } catch (IOException | ClassNotFoundException e) {
                // Handle exceptions or logging as needed
                continue;
            }
        }

        return resultBlocks;
    }

    public ArrayList<Block> getBlocksUntilHash(String acceptedHash) {
        ArrayList<Block> resultBlocks = new ArrayList<>();
        ArrayList<Block> blockList = this.user.getChain().getChain();

        // Iterate through the blockList from the end
        for (int i = blockList.size() - 1; i >= 0; i--) {
            Block currentBlock = blockList.get(i);

            // Check if the current block's hash is equal to the accepted hash
            if (acceptedHash.equals(Help.HashToStr(currentBlock.getHash()))) {
                // Add the current block to the result and break out of the loop
                resultBlocks.add(currentBlock);
                break;
            } else {
                // Add the current block to the result since it doesn't match the accepted hash
                resultBlocks.add(currentBlock);
            }
        }

        Collections.reverse(resultBlocks);

        return resultBlocks;
    }

    public boolean check_tail(String hash){
        String tail = Help.HashToStr(user.getLast().getHash());
        return tail.equals(hash);
    }

    public boolean check_contain(String hash){
        
        return user.getChain().containBlock(hash);
    }


    public static ArrayList<String> extractHashes(String input) {
        ArrayList<String> hashList = new ArrayList<>();
        
        // Split the input string by "/"
        String[] hashes = input.split("/");
        
        // Add each hash to the ArrayList
        for (String hash : hashes) {
            // Trim leading and trailing whitespaces
            String trimmedHash = hash.trim();
            
            // Check if the hash is not empty before adding
            if (!trimmedHash.isEmpty()) {
                hashList.add(trimmedHash);
            }
        }
        
        return hashList;
    }

    public ArrayList<Integer> getAllAddress(){
        return new ArrayList<>(serverPortsMap.values());
    }

    public void displayAddresses(){
        System.out.println(Arrays.toString(getAllAddress().toArray()));
    }

    public void check(){
        for(Socket s: this.sockets){
            System.out.println(s.isClosed());
        }
    }

    public Socket removeByValue(int valueToRemove) {
        Iterator<Map.Entry<Socket, Integer>> iterator = this.serverPortsMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Socket, Integer> entry = iterator.next();
            if (entry.getValue() == valueToRemove) {
                iterator.remove();
                return entry.getKey();
            }
        }
        return null;
    }

    public void sendMessage(Block message) {
        
            ObjectOutputStream objectOutputStream = null;
            for (Socket socket: this.sockets){
                objectOutputStream = this.servers.get(socket);
                if (objectOutputStream != null){
                    try {
                        objectOutputStream.writeObject(message);
                        objectOutputStream.flush();
                    } catch (IOException e) {
                        this.servers.put(socket, null);
                        this.serverPortsMap.put(socket, null);
                    }
                    
                    // System.out.println(peerName + " sent block");
                }
            }
            this.servers.values().removeIf(Objects::isNull);
            this.serverPortsMap.values().removeIf(Objects::isNull);
            // System.out.println(this.servers.size());
        
    }

    public void sendActivation() {
        String msg = "Alive";
        ObjectOutputStream objectOutputStream = null;
        for (Socket socket: this.sockets){
            objectOutputStream = this.servers.get(socket);
            if (objectOutputStream != null){
                try {
                    objectOutputStream.writeObject(msg);
                    objectOutputStream.flush();
                } catch (IOException e) {
                    this.servers.put(socket, null);
                    this.serverPortsMap.put(socket, null);
                }
                
                // System.out.println(peerName + " sent block");
            }
        }
        this.servers.values().removeIf(Objects::isNull);
        this.serverPortsMap.values().removeIf(Objects::isNull);
        // System.out.println(this.servers.size());    
}

    public Fullchain requestChain(int port) {
        Socket socket = null;
        ObjectOutputStream oos = null;
        ObjectInputStream ois = null;
        Fullchain message = null;
        try {
            socket = new Socket("localhost", port);
        } catch (UnknownHostException e) {
            return null;
        } catch (IOException e) {
            
            return null;
        }

        //write to socket using ObjectOutputStream
        try {
            oos = new ObjectOutputStream(socket.getOutputStream());
            
            oos.writeObject("Chain");
            ois = new ObjectInputStream(socket.getInputStream());
            
            message = (Fullchain) ois.readObject();
        } catch (IOException e) {
            
            return null;
        } catch (ClassNotFoundException e) {
            
            return null;
        }
        if (message == null){
            System.out.println("got null");
            return null;
        }
        System.out.println("Message: " + Integer.toString(message.getHeight()));
        return message;
    
    }

    public Pair<UTXOPool, Fullchain> PoolChainGenerator() {
        
        UTXOPool pool = user.getUtxoPool();
        // UTXOPool pool = null;
        Fullchain chain = user.getChain();
        Pair<UTXOPool, Fullchain> pair = new Pair<>(pool, chain);
        return pair;

    }


    public void sendAddress(Socket socket, ObjectOutputStream objectOutputStream, int message) {

        try {            
            objectOutputStream.writeObject(message);
            objectOutputStream.flush();
            
            // System.out.println(peerName + " sent address!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // add socket for sending msg
    public void addSocket(int port){                                                    // listening port
        Socket socket = null;
        try {
            // socket = new Socket("localhost", port);
            socket = new Socket();
            socket.connect(new InetSocketAddress("localhost", port), 0);
            
            this.serverPortsMap.put(socket, port);
            System.out.print("port: ");
            System.out.println(this.serverPortsMap.get(socket));
            
        } catch (UnknownHostException e) {
            
            return;
        } catch (IOException e) {
            
            return;
        }
        this.sockets.add(socket);
        ObjectOutputStream objectOutputStream = null;
        try {
            objectOutputStream = new ObjectOutputStream(socket.getOutputStream());
        } catch (IOException e) {
            
            e.printStackTrace();
        }
        this.servers.put(socket, objectOutputStream);
        sendAddress(socket, objectOutputStream, this.port);
    }

    public Socket getSocket(){
        
        return this.sockets.get(0);
    }



    public void startMining(){
        
        this.MiningTread.start();
       
       
    }

    private int getMinLength(List<List<String>> lists) {
        int minLength = Integer.MAX_VALUE;
        for (List<String> list : lists) {
            minLength = Math.min(minLength, list.size());
        }
        return minLength;
    }

    private int findCommonIndex(List<List<String>> lists) {
        int minLength = getMinLength(lists);
        for (int i = minLength - 1; i >= 0; i--) {
            String commonValue = lists.get(0).get(i);
            boolean allMatch = true;

            for (List<String> list : lists) {
                if (list.get(i).equals(commonValue)==false) {
                    allMatch = false;
                    break;
                }
            }

            if (allMatch) {
                return i;
            }
        }

        return -1; // No common value found
    }

    private static List<Block> getCorrespondingBlocks(List<List<Block>> Blists, List<String> mostFrequentList) {
        List<Block> correspondingBlocks = new ArrayList<>();

        for (int i = 0; i < Blists.size(); i++) {
            List<String> hashList = convertToHashList(Collections.singletonList(Blists.get(i))).get(0);
            if (hashList.equals(mostFrequentList)) {
                correspondingBlocks.addAll(Blists.get(i));
            }
        }

        return correspondingBlocks;
    }


    public Pair<List<String>, List<Block>> findMostFrequentList(List<List<Block>> Blists) {
        Map<List<String>, Integer> frequencyMap = new HashMap<>();
        List<List<String>> lists = convertToHashList(Blists);

        for (List<String> list : lists) {
            frequencyMap.put(list, frequencyMap.getOrDefault(list, 0) + 1);
        }

        List<String> mostFrequentList = null;
        int maxFrequency = 0;

        for (Map.Entry<List<String>, Integer> entry : frequencyMap.entrySet()) {
            if (entry.getValue() > maxFrequency) {
                maxFrequency = entry.getValue();
                mostFrequentList = entry.getKey();
            }
        }
        List<Block> correspondingBlocks = getCorrespondingBlocks(Blists, mostFrequentList);

        return new Pair<>(mostFrequentList, correspondingBlocks);
    }

    public Pair<Integer, List<Block>> findBestChain(List<List<Block>> lists, List<Block> own){
       
        Pair<List<String>, List<Block>> majority = findMostFrequentList(lists);
        List<String> majorityHash = majority.getKey();
        List<Block> majorityBlock = majority.getValue();
        // List<String> majorityBlockHash = convertBlockListToHashList(majorityBlock);
        List<String> ownBlockHash = convertBlockListToHashList(own);
        List<List<String>> combinedList = new ArrayList<>();

        // Combine the two lists into a list of lists
        combinedList.add(new ArrayList<>(ownBlockHash));
        combinedList.add(new ArrayList<>(majorityHash));
        int branchPoint = findCommonIndex(combinedList);

        return new Pair<>(branchPoint, majorityBlock);
    }

    private static List<String> convertBlockListToHashList(List<Block> blockList) {
        List<String> hashList = new ArrayList<>();

        for (Block block : blockList) {
            hashList.add(Help.HashToStr(block.getHash()));
        }

        return hashList;
    }

    public static List<List<String>> convertToHashList(List<List<Block>> listOfListsOfBlocks) {
        List<List<String>> listOfListsOfHashes = new ArrayList<>();

        for (List<Block> blockList : listOfListsOfBlocks) {
            List<String> hashList = new ArrayList<>();
            for (Block block : blockList) {
                hashList.add(Help.HashToStr(block.getHash()));
            }
            listOfListsOfHashes.add(hashList);
        }

        return listOfListsOfHashes;
    }

    public void switchBranch(List<List<Block>> lists){
        ArrayList<Block> own = this.user.getChain().getLastN(10);
        Pair<Integer, List<Block>> pair = findBestChain(lists, own);
        user.switchBranch(pair);
    }

    public void save(){
        try (FileOutputStream fileOutputStream = new FileOutputStream("User.ser")) {
            ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);
            
            objectOutputStream.writeObject(this.user);
            
            objectOutputStream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void startThread() {
        // Create and start the thread
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                // Call the function when user enters "yes"
                while (true) {
                    Scanner scanner = new Scanner(System.in);
                    System.out.println("Enter 'yes' to call the function: ");
                    String input = scanner.nextLine();
                    if (input.equalsIgnoreCase("yes")) {
                        sendMessage(user.getChain().getLast());
                    } else {
                        System.out.println("Input was not 'yes'.");
                    }
                }
            }
        });
        thread.start();
    }
    public void startThread2() {
        // Create and start the thread
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                // Call the function when user enters "yes"
                while (true) {
                    Scanner scanner = new Scanner(System.in);
                    System.out.println("Enter 'yes' to call the function: ");
                    String input = scanner.nextLine();
                    if (input.equalsIgnoreCase("yes")) {
                        startMining();
                    } else {
                        System.out.println("Input was not 'yes'.");
                    }
                }
            }
        });
        thread.start();
    }

    public void startThread3() {
        // Create and start the thread
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                // Call the function when user enters "yes"
                while (true) {
                    Scanner scanner = new Scanner(System.in);
                    System.out.println("Enter 'yes' to call the function: ");
                    String input = scanner.nextLine();
                    if (input.equalsIgnoreCase("yes")) {
                        Fullchain c = new Fullchain();
                        Fullchain e =user.getChain();
                        byte[] h = e.getLast().getHash();
                        for (Block block: e.getChain()){
                            if (Help.HashToStr(h).equals(Help.HashToStr(block.getHash()))){
                                break;
                            }
                            c.addBlock(block);
                            c.getUtxoPool().addAllUtxos(block);
                        }

                        
                        Node newer = new Node(c, "PK2.ser", "PVK2.ser");
                        ArrayList<Transaction> list= newer.getTransactions();
                        Block bp = newer.packaging(list);
                        if (bp == null){
                            continue;
                        }
                        try {
                            bp = Miner.Mining(bp, user.getChain().getDifficyly());
                        } catch (InterruptedException e1) {
                            e1.printStackTrace();
                        }
                        System.out.println(Help.HashToStr(bp.getHash()));
                        newer.getChain().showBlockOrdered();
                        System.out.println("-----------------------------------------------------");
                        newer.addBlock(bp);
                        newer.getChain().showBlockOrdered();
                        Pair<ArrayList<Block>,UTXOPool> b = user.getChain().checkBranch(bp);
                    
                        System.out.println(b);
                        if (b!=null){
                            int he = user.getChain().addBranch(bp, user.pending);
                            
                            System.out.println(he);
                            boolean longer = user.getChain().checkLonger(he);
                            System.out.println(longer);
                            if (longer){
                                System.out.println("longer");  
                                Pair<ArrayList<Block>, UTXOPool> blocks = user.getChain().getBranchMap().get(new Pair<>(Help.HashToStr(bp.getHash()), bp.getHeight()));
                                user.switchBranch(blocks.getKey(), blocks.getValue());
                                System.out.println("end switch!!!!!!!!!!!");
                            }
                            user.getChain().showBlockOrdered();
                            System.out.println("-----------------------------------------------------");
                            newer.getChain().showBlockOrdered();

                        }
                    } else {
                        System.out.println("Input was not 'yes'.");
                    }
                }
            }
        });
        thread.start();
    }

    public static boolean isSocketAlive(Socket socket) {
        try {
            // Perform a small operation on the socket to check if it's still alive
            // For example, you can check if the input or output stream is still open
            return !(socket.isClosed() || !socket.isConnected() || socket.getInputStream().read() == -1);
        } catch (IOException e) {
            // An exception occurred, meaning the socket is likely closed
            return false;
        }
    }

    public void checkAndRemoveClosedSockets() {
        Iterator<Map.Entry<Socket, Integer>> iterator = serverPortsMap.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Socket, Integer> entry = iterator.next();
            Socket socket = entry.getKey();
            if (isSocketAlive(socket)) {
                System.out.print("Removing");
                iterator.remove(); // Remove closed socket from the map
                System.out.println("Closed socket removed: " + socket);
            }
        }
    }

    public void sendQuit() {
        
        ObjectOutputStream objectOutputStream = null;
        for (Socket socket: this.sockets){
            objectOutputStream = this.servers.get(socket);
            if (objectOutputStream != null){
                try {
                    objectOutputStream.writeObject(Integer.toString(port));
                    objectOutputStream.flush();
                } catch (IOException e) {
                    this.servers.put(socket, null);
                    this.serverPortsMap.put(socket, null);
                }
                
                System.out.println(peerName + " sent quit");
            }
        }
        this.servers.values().removeIf(Objects::isNull);
        this.serverPortsMap.values().removeIf(Objects::isNull);
        System.out.println(this.servers.size());
    
    }

    public static boolean isInteger(String str) {
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static boolean startsWithBlock(String str) {
        return str.startsWith("Block");
    }

    
        public static String[] splitString(String str) {
            return str.split(":");
        }
    
        
    

    public static void main(String[] args) {
        
        int port1 = 12345;
        int port2 = 54321;
        // int port3 = 11111;
        
        

        SimplePeer peer1 = new SimplePeer(port1, "Peer 1", "PK.ser", "PVK.ser");
        // SimplePeer peer2 = new SimplePeer(port2, "Peer 2");
        // SimplePeer peer3 = new SimplePeer(port3, "Peer 3");
        

        peer1.startServer();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            peer1.sendQuit();
            peer1.user.getChain().showBlockOrdered();
        }));
        
        peer1.addSocket(port2);
        peer1.startPeriodicTask();
        peer1.startMining();
        peer1.keepActive();

        // Socket s = peer1.getSocket();

        // while (true) {
        //     Scanner scanner = new Scanner(System.in);
        //     System.out.println("Enter 'yes' to call the function: ");
        //     String input = scanner.nextLine();
        //     if (input.equalsIgnoreCase("yes")) {
        //         System.out.println(s.isConnected());
        //         System.out.println(s.isClosed());
        //     } else {
        //         System.out.println("Input was not 'yes'.");
        //     }
        // }
        
        // peer1.startPeriodicTask();
        // peer1.startThread2();
        
        // peer1.requestChain(port2);
       

        // peer1.startThread3();
        



       
        
     
    }
}
