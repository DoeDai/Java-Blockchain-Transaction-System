import java.awt.*;
import javax.swing.*;
import javax.swing.text.*;
public final class LengthRestrictedDocument extends PlainDocument {

  private final int limit;

  public LengthRestrictedDocument(int limit) {
    this.limit = limit;
  }

  @Override
  public void insertString(int offs, String str, AttributeSet a)
      throws BadLocationException {
    if (str == null)
      return;

    if ((getLength() + str.length()) <= limit) {
      super.insertString(offs, str, a);
    }
  }

  public static void main(String[] args){
    JFrame frame = new JFrame("GUI");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 1000);

        
        JTextPane Transactions = new JTextPane();
        Transactions.setContentType("text/html"); 
        Transactions.setText("<html>Hello World</html>"); 
        Transactions.setEditable(false); 
        Transactions.setBackground(null); 
        Transactions.setBorder(null); 


        //Creating the panel at bottom and adding components
        JPanel panel = new JPanel(); 
        JLabel label = new JLabel("Enter Tx hash");
        JTextField tf = new JTextField(10); 
        JButton Initial = new JButton("Initial");
        JButton Refresh = new JButton("Refresh");

        tf.setDocument(new LengthRestrictedDocument(64));

        frame.add(Transactions);
        panel.add(label); 
        panel.add(tf);
        panel.add(Initial);
        panel.add(Refresh);

        
        frame.getContentPane().add(BorderLayout.SOUTH, panel);
        frame.getContentPane().add(BorderLayout.CENTER, Transactions);
        frame.setVisible(true);

      }
  
}