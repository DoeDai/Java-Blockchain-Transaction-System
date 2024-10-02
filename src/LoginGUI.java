import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.security.PrivateKey;

public class LoginGUI extends JFrame {
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField addressField;
    private GUIV2 wallet;

    public LoginGUI() {
        super("Login");
        wallet = null;
        JLabel info = new JLabel("Login Page: ");
        JLabel advice = new JLabel("Please enter the key pair");
        JLabel usernameLabel = new JLabel("Public:");
        JLabel passwordLabel = new JLabel("Private:");
        JLabel addressLabel = new JLabel("Miner address:");
        usernameField = new JTextField(100);
        passwordField = new JPasswordField(100);
        addressField = new JTextField(100);
        JButton loginButton = new JButton("Login");

        
        setLayout(new GridLayout(5, 2));
        add(info);
        add(advice);
        add(usernameLabel);
        add(usernameField);
        add(passwordLabel);
        add(passwordField);
        add(addressLabel);
        add(addressField);
        add(new JLabel()); 
        add(loginButton);

        
        loginButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                String username = usernameField.getText();
                String password = new String(passwordField.getPassword());
                String address = addressField.getText();
                int port = 54321;
                try {
                    port = Integer.parseInt(address);
                    if (verifyKey(username, password)) {
                        wallet = new GUIV2(Help.recoverPublicKey(username), Help.recoverPrivateKey(password), port);
                        openMainGUI();
                    } else {
                        JOptionPane.showMessageDialog(LoginGUI.this, "Invalid username or password", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (NumberFormatException a) {
                    JOptionPane.showMessageDialog(LoginGUI.this, "Invalid address format", "Error", JOptionPane.ERROR_MESSAGE);
                }
                
                
            }
        });

        
        setSize(300, 150);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setVisible(true);
    }

    private boolean verifyKey(String publicKey, String privateKey){
        if (!checkMod4(publicKey)){
            return false;
        }
        if (!checkMod4(privateKey)){
            return false;
        }
        if (!Verify.isValidPrivateKey(Help.StrToKey(privateKey))){
            return false;
        }
        PrivateKey pri = Help.recoverPrivateKey(privateKey);
        
        
        byte[] byteArray = new byte[4];
        byte[] signature = Help.getSig(byteArray, pri);
        
        return Verify.check(Help.StrToKey(publicKey), byteArray, signature);
    }

    public static boolean checkMod4(String hexString) {
        
        if (hexString.length() % 4 != 0) {
            return false;
        }
        return true;
    }



    private void openMainGUI() {
        
        wallet.setUp();

        
        dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                new LoginGUI();
            }
        });
    }
}
