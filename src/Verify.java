import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Stack;

public class Verify {
    public byte[] dup(byte[] object) {
        return Arrays.copyOf(object, object.length);
    }

    public byte[] hash(byte[] object) {
        return Help.generateHash(object);
    }

    public boolean equal(byte[] object1, byte[] object2) {
        
        return Arrays.equals(object1, object2);

    }

    public static boolean isValidPrivateKey(byte[] encodedPrivateKey) {
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("EC");
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(encodedPrivateKey);
            PrivateKey privateKey = keyFactory.generatePrivate(keySpec);
            // If no exception is thrown, then the private key is valid
            return true;
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            // If an exception is thrown, then the private key is invalid
            return false;
        }
    }

    public static boolean isValidPublicKey(byte[] encodedPublicKey) {
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("EC");
            X509EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(encodedPublicKey);
            PublicKey publicKey = keyFactory.generatePublic(publicKeySpec);
            return true; // If no exceptions are thrown, it's a valid public key
        } catch (Exception e) {
            return false; // Exception indicates an invalid public key
        }
    }

    public static boolean check(byte[] pubKey, byte[] message, byte[] signature) {

        EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(pubKey);

        KeyFactory keyFactory = null;
        try {
            keyFactory = KeyFactory.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }

        PublicKey publicKey = null;
        try {
            publicKey = keyFactory.generatePublic(publicKeySpec);
        } catch (InvalidKeySpecException e) {
            
            e.printStackTrace();
        }

        

        Signature ecdsaVerify = null;
        try {
            ecdsaVerify = Signature.getInstance("SHA256withECDSA");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }

        try {
            ecdsaVerify.initVerify(publicKey);
        } catch (InvalidKeyException e) {
           
            e.printStackTrace();
        }
        try {
            ecdsaVerify.update(message);
        } catch (SignatureException e) {
            
            e.printStackTrace();
        } 
        boolean result = false;
        try {
            result = ecdsaVerify.verify(signature);
        } catch (SignatureException e) {
            
            e.printStackTrace();
        }
        return result;
    }

    public static boolean tx_verification(String script){
        String[] commands = script.split(" ");
        Stack<String> stack = new Stack<>();
        for (String command: commands){
            // System.out.println(stack);
            if (command.startsWith("OP_")){
                // System.out.println(command);
                String type = command.substring(3);
                if (type.equals("DUP")){
                    if (stack.size() < 1){
                        return false;
                    }
                    String duplication = stack.peek();
                    stack.push(duplication);
                }
                else if (type.equals("EQUAL")){
                    if (stack.size() < 2){
                        return false;
                    }
                    String first = stack.pop();
                    String second = stack.pop();
                    if (!first.equals(second)){
                        return false;
                    }
                }
                else if(type.equals("HASH")){
                    if (stack.size() < 1){
                        return false;
                    }
                    String address = stack.pop();
                    byte[] addressKey = Help.StrToKey(address);
                    String addressHash = Help.HashToStr(Help.generateHash(addressKey));
                    
                    stack.push(addressHash);
                }
                else if(type.equals("SIG")){
                    if (stack.size() < 1){
                        return false;
                    }
                    String address = stack.pop();
                    String sig = stack.pop();
                    String target = stack.pop();
                    return check(Help.StrToKey(address), Help.StrToHash(target), Help.StrToHash(sig));
                }
            }
            else{
                stack.push(command);
            }
        }
        return false;

    }
}
