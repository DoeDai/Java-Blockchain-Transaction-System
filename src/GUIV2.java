import java.util.ArrayList;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.security.PrivateKey;
import java.security.PublicKey;  

public class GUIV2 {

    private PrivateKey prikey;
    private PublicKey pubkey;
    private int address;


    public GUIV2(PublicKey pubkey, PrivateKey prikey, int address){
        
        // System.out.println(Help.KeyToStr(user.getRawPK()));
        this.prikey = prikey;
        this.pubkey = pubkey;
        this.address = address;

       
    }

    public void send_tx(Transaction tx){
      InetAddress host = null;
      try {
        host = InetAddress.getLocalHost();
      } catch (UnknownHostException e) {
        e.printStackTrace();
      }
      Socket socket = null;
      ObjectOutputStream oos = null;
      ObjectInputStream ois = null;

      try {
        socket = new Socket(host.getHostName(), this.address);
      } catch (UnknownHostException e) {
        e.printStackTrace();
      } catch (IOException e) {
        JOptionPane.showMessageDialog(null, "The miner is not active, please connect to other miners", "Connection failed", JOptionPane.INFORMATION_MESSAGE);
        return;
      }
      
      // System.out.println("Sending request to Socket Server");
      try {
        oos = new ObjectOutputStream(socket.getOutputStream());
        oos.writeObject(tx);
        ois = new ObjectInputStream(socket.getInputStream());
      } catch (IOException e) {
        e.printStackTrace();
      }
      
      
      
     String message = null;
      try {
        message = (String) ois.readObject();
      } catch (ClassNotFoundException e) {
        e.printStackTrace();
      } catch (IOException e) {
        e.printStackTrace();
      }
      System.out.println(message);
      
      try {
        ois.close();
        oos.close();
      } catch (IOException e) {
        e.printStackTrace();
      }

    }

    private void openInputDialog() {
      
      String value = JOptionPane.showInputDialog("Enter Block hash", "Enter some value:");


      if (value != null && !value.isEmpty()) {
            displayValue(value);
        } else {
            JOptionPane.showMessageDialog(null, "No value entered", "Input Dialog Result", JOptionPane.INFORMATION_MESSAGE);
      }
  }

  
      public static String combineStrings(String str1, String str2) {
          return str1 + str2;
      }
  
      private void displayValue(String value) {
        // Display value in another prompt
        Block block = fetch_Block(value);
        if (block == null){
          JOptionPane.showMessageDialog(null, "Can't find, please try again later.", "Entered Value", JOptionPane.INFORMATION_MESSAGE);
          return;
        }
        ArrayList<Transaction> txs = block.geTransactions();
        StringBuilder txsString = new StringBuilder();
        // txsString.append("Transactions:\n");
        for (Transaction tx : txs) {
          txsString.append("Transaction: ").append(Help.HashToStr(tx.getHash())).append("\n").append("Total value: ").append(Double.toString(tx.getTotal())).append("\n").append("\n"); // Append each transaction followed by a newline
          ArrayList<Transaction.Output> outs = tx.getOututs();
          for (Transaction.Output out: outs){
            txsString.append("Receiver: ").append(Help.HashToStr(out.getAddress())).append("\nValue: ").append(Double.toString(out.getValue())).append("\n").append("\n");
          }
          txsString.append("End Transaction-------------------------------------------").append("\n").append("\n");

        }
        JTextArea texta = new JTextArea(5, 15);
        texta.setText(txsString.toString());
        texta.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(texta);
        scrollPane.setPreferredSize(new java.awt.Dimension(600, 600));
        
        JOptionPane.showMessageDialog(null, scrollPane, "Transaction in the blcok", JOptionPane.INFORMATION_MESSAGE);
      }
  



    public Fullchain fetch_chain(){
      InetAddress host = null;
      try {
        host = InetAddress.getLocalHost();
      } catch (UnknownHostException e) {
        e.printStackTrace();
      }
      Socket socket = null;
      ObjectOutputStream oos = null;
      ObjectInputStream ois = null;

      try {
        socket = new Socket(host.getHostName(), this.address);
      } catch (UnknownHostException e) {
        e.printStackTrace();
      } catch (IOException e) {
        JOptionPane.showMessageDialog(null, "The miner is not active, please connect to other miners", "Connection failed", JOptionPane.INFORMATION_MESSAGE);
        return null;
      }
      
      // System.out.println("Sending request to Socket Server");
      try {
        oos = new ObjectOutputStream(socket.getOutputStream());
        oos.writeObject("Chain");
        ois = new ObjectInputStream(socket.getInputStream());
      } catch (IOException e) {
        e.printStackTrace();
      }
      
      
      
      
      Fullchain message = null;
      try {
        message = (Fullchain) ois.readObject();
      } catch (ClassNotFoundException e) {
        e.printStackTrace();
      } catch (IOException e) {
        e.printStackTrace();
      }
      // System.out.println("Message: " + message.getHeight());
      //close resources
      try {
        ois.close();
        oos.close();
      } catch (IOException e) {
        e.printStackTrace();
      }

      return message;
    }

    public Block fetch_Block(String hash){
      InetAddress host = null;
      
      try {
        host = InetAddress.getLocalHost();
      } catch (UnknownHostException e) {
        e.printStackTrace();
      }
      Socket socket = null;
      ObjectOutputStream oos = null;
      ObjectInputStream ois = null;

      try {
        socket = new Socket(host.getHostName(), this.address);
      } catch (UnknownHostException e) {
        e.printStackTrace();
      } catch (IOException e) {
        JOptionPane.showMessageDialog(null, "The miner is not active, please connect to other miners", "Connection failed", JOptionPane.INFORMATION_MESSAGE);
        return null;
      }
      // System.out.println("Sending request to Socket Server");
      try {
        oos = new ObjectOutputStream(socket.getOutputStream());
        oos.writeObject("Block:" + hash);
        ois = new ObjectInputStream(socket.getInputStream());
      } catch (IOException e) {
        e.printStackTrace();
      }
      
      
      
      Block message = null;
      try {
        message = (Block) ois.readObject();
      } catch (ClassNotFoundException e) {
        e.printStackTrace();
      } catch (IOException e) {
        e.printStackTrace();
      }
      // System.out.println("Message: " + message.getHeight());
      //close resources
      try {
        ois.close();
        oos.close();
      } catch (IOException e) {
        e.printStackTrace();
      }

      return message;
    }

    public void setUp(){

        JFrame frame = new JFrame("GUI");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1500, 1300);
    
        String public_key = Help.HashToStr(Help.generateHash(this.pubkey.getEncoded()));
      
        // String private_key = Help.HashToStr(miner.getRawPVK());
        String detail = "<html> Public Key: "+public_key;
    
    
        JPanel Cpanel = new JPanel();
        JPanel CTpanel = new JPanel();
        JPanel CBpanel = new JPanel();
        JPanel CCpanel = new JPanel();
        JPanel TTpanel = new JPanel();
        JPanel TBpanel = new JPanel();
        JPanel Tpanel = new JPanel();
        JTextPane info = new JTextPane();
        JLabel Wlabel = new JLabel("Wallet:");
        info.setContentType("text/html");
        info.setText(detail);
        info.setEditable(false); 
        info.setBackground(null); 
        info.setBorder(null); 
        Font f = new Font(Font.SANS_SERIF, 3, 1);
        info.setFont(f);
        
    
        JTextPane Transactions = new JTextPane();
        JScrollPane jsp = new JScrollPane(Transactions, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        Transactions.setContentType("text/html"); 
        Transactions.setText("None"); 
        Transactions.setEditable(false); 
        Transactions.setPreferredSize(new Dimension(500, 500));
        jsp.setBackground(null);
        jsp.setBorder(null); 
        jsp.setMaximumSize(new Dimension(1000, 500));
        jsp.setPreferredSize(new Dimension(1000, 500));
    
        JTextPane Blocks = new JTextPane();
        JScrollPane jsp2 = new JScrollPane(Blocks, JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        Blocks.setContentType("text/html"); 
        Blocks.setText("None"); 
        Blocks.setEditable(false); 
        Blocks.setPreferredSize(new Dimension(500, 500));
        jsp2.setBackground(null); 
        jsp2.setBorder(null); 
        jsp2.setMaximumSize(new Dimension(1000, 300));
        jsp2.setPreferredSize(new Dimension(1000, 300));
        
        
    
    
        //Creating the panel at bottom and adding components
        JPanel panel = new JPanel(); // the panel is not visible in output
        JLabel label = new JLabel("Enter Tx hash 1");
        JLabel label11 = new JLabel("Enter Tx hash 2");
        JLabel label2 = new JLabel("Enter recever 1");
        JLabel label3 = new JLabel("Enter value");
        JTextField tf = new JTextField(10); // accepts upto 10 characters
        JTextField index = new JTextField(2);
        JTextField tf2 = new JTextField(10); // accepts upto 10 characters
        JTextField index2 = new JTextField(2);
        
        JTextField receiver_1 = new JTextField(10);
        JTextField value = new JTextField(10);
        JTextField Cvalue = new JTextField(10);
        tf.setDocument(new LengthRestrictedDocument(64));
        JButton Initial = new JButton("Initial");
        JButton Refresh = new JButton("Refresh");
        JButton Block = new JButton("Blocks");
        JButton Explore = new JButton("Explore");
        Explore.addActionListener(new ActionListener() {
          public void actionPerformed(ActionEvent e) {
              openInputDialog();
          }
      });
        Refresh.addActionListener(new ActionListener(){  
          public void actionPerformed(ActionEvent e){
            String pk = Help.HashToStr(Help.generateHash(pubkey.getEncoded()));
            Fullchain chain = fetch_chain();
            if (chain!=null){
              ArrayList<Block> list = chain.getChain();
              ArrayList<Triplet<String, Double, Integer>> t = new ArrayList<>();
              for (Block block:list){
                String height = Integer.toString(block.getHeight());
                  ArrayList<Transaction> txs = block.geTransactions();
                  for (Transaction tx:txs){
                      ArrayList<Transaction.Output> outputs = tx.getOututs();
                      for (int i=0; i < outputs.size(); i++){
                          boolean v = pk.equals(Help.HashToStr(outputs.get(i).getAddress()));
                          // System.out.println(Help.KeyToStr(outputs.get(i).getAddress()));
                          UTXO utxo = new UTXO(tx.getHash(), i);
                          boolean f = chain.getUtxoPool().contains(utxo);
                          if (v && f){
                            String title = "Block "+height+": "+Help.HashToStr(tx.getHash());
                            Triplet<String, Double, Integer> triplet = new Triplet<String, Double, Integer>(title, outputs.get(i).getValue(), i);
                            t.add(triplet);
                          }
                      }
                  }

              }
              // System.out.println(t.size());
              
              String a = "";
              for (Triplet<String, Double, Integer> tri: t){
                  a = a + "<html><p>"+ tri.getFirst()+"<br/>No."+ Integer.toString(tri.getThird()) + "<br/>Value: " + Double.toString(tri.getSecond())+ "<br/>"+ "<br/>";
              }
              
              
              Transactions.setText(a);
            }else{
              
              Transactions.setText("Connection failed, try other miner please.");

            }
    
          }  
        });
    
        Initial.addActionListener(new ActionListener(){  
          public void actionPerformed(ActionEvent e){
    
            boolean progress = true;
    
            Transaction tx = new Transaction();
            String Sptx = tf.getText();
            String Sptx2 = tf2.getText();
            String Sreceiver1 = receiver_1.getText();
            String Svalue = value.getText();
            String Change = Cvalue.getText();
            String Sindex = index.getText();
            String Sindex2 = index2.getText();
            double d = 0;
            double c = 0;
            int ind = 0;
            int ind2 = 0;
            if (Sreceiver1.length() == 0){
              progress = false;
              JOptionPane.showMessageDialog(frame, "Enter a valid address", "ERROR", JOptionPane.ERROR_MESSAGE);
            }
    
            try{
              d = Double.parseDouble(Svalue);
              c = Double.parseDouble(Change);
              ind = Integer.parseInt(Sindex);
            }
            catch(NumberFormatException exception){
              progress = false;
              JOptionPane.showMessageDialog(frame, "Enter valid values", "ERROR", JOptionPane.ERROR_MESSAGE);
            }
    
            if(Sptx.length()!=64){
              progress = false;
              JOptionPane.showMessageDialog(frame, "Enter a valid Tx hash with 64 characters", "ERROR", JOptionPane.ERROR_MESSAGE);
            }

            if (Sptx2.trim().isEmpty()) {
              Sptx2=null;
              Sindex2 = null;
            }
            else{
              if(Sptx2.length()!=64){
                progress = false;
                JOptionPane.showMessageDialog(frame, "Enter a valid Tx hash with 64 characters", "ERROR", JOptionPane.ERROR_MESSAGE);
              }
              try{
               
                ind2 = Integer.parseInt(Sindex2);
              }
              catch(NumberFormatException exception){
                progress = false;
                JOptionPane.showMessageDialog(frame, "Enter valid values", "ERROR", JOptionPane.ERROR_MESSAGE);
              }
            }
    
            
    
            if (progress == true){
              tx.AddInput(Help.StrToHash(Sptx), ind, pubkey.getEncoded());
              if(Sindex2!=null){
                tx.AddInput(Help.StrToHash(Sptx2), ind2, pubkey.getEncoded());
              }
            
              tx.AddOutput(d, Help.StrToHash(Sreceiver1));
              if(c!=0){
                tx.AddOutput(c, Help.generateHash(pubkey.getEncoded()));
              }
              
              
              
              
    
              tx.AddSig(0, prikey);
              if(Sindex2!=null){
                tx.AddSig(1, prikey);
              }
              
              tx.Hash();
                        
              send_tx(tx);
              
              System.out.println("Created Transaction hash: "+Help.HashToStr(tx.getHash()));
              System.out.println("Number of inputs: "+Integer.toString(tx.getNumIn()));
              System.out.println("Number of outputs: "+Integer.toString(tx.getNumOut()));
              
    
            }
    
            
          }  
        });
    
        Block.addActionListener(new ActionListener(){  
          public void actionPerformed(ActionEvent e){
            
            Fullchain chain = fetch_chain();
            if(chain!=null){
              Blocks.setText(chain.getBlockHashOrdered());
            }
            else{
              Blocks.setText("Please connect to another miner.");
            }
            
    
          }  
        });
        
        CTpanel.add(Wlabel);
        CBpanel.add(jsp);
        CCpanel.add(jsp2);
        Cpanel.setLayout(new BorderLayout());
        Cpanel.add(CTpanel, BorderLayout.NORTH);
        Cpanel.add(CBpanel, BorderLayout.CENTER);
        Cpanel.add(CCpanel, BorderLayout.SOUTH);
        panel.add(label); // Components Added using Flow Layout
        
        panel.add(tf);
        panel.add(index);
        panel.add(label11);
        panel.add(tf2);
        panel.add(index2);
        panel.add(label2);
        panel.add(receiver_1);
        panel.add(label3);
        panel.add(value);
        panel.add(Cvalue);

        panel.add(Initial);
        TTpanel.add(info);
        TBpanel.add(Refresh);
        TBpanel.add(Block);
        TBpanel.add(Explore);
        Tpanel.setLayout(new BorderLayout());
        Tpanel.add(TTpanel, BorderLayout.NORTH);
        Tpanel.add(TBpanel, BorderLayout.CENTER);
        frame.getContentPane().add(BorderLayout.NORTH, Tpanel);
        frame.getContentPane().add(BorderLayout.CENTER, Cpanel);
        frame.getContentPane().add(BorderLayout.SOUTH, panel);
        frame.setVisible(true);

    }
}
