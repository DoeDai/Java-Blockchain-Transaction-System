import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.SignatureException;
import java.sql.Timestamp;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Random;


public class Help {

    public static final byte[] GPH = new byte[34];
    public static List<Integer> conserved = Arrays.asList(54321, 9876);
    public static int difficulty = 2;
    public static double reward = 100;
    public static final String Genesis_hash = "E0F6A7BC7B8402B33514784B4CC7FC6DA654033E8A4203119BFEFC8295780448";
    

    public static byte[] generateHash(String str) {  
        try {  
            MessageDigest digest = MessageDigest.getInstance("SHA-256");  
 
            byte[] hash = digest.digest(str.getBytes("UTF-8"));  
            return hash; 
        }   
        catch (Exception e) {  
            throw new RuntimeException(e);  
        }  
    }

    public static void addDifficulity() {  
        difficulty++;
    }

    public static void decreaseDifficulity() {  
        difficulty--;
    }



    public static long checkDifficulity(Timestamp timestamp1, Timestamp timestamp2) { 
        long milliseconds1 = timestamp1.getTime(); 
        long milliseconds2 = timestamp2.getTime(); 
        long differenceInMilliseconds = milliseconds2 - milliseconds1; 
        long differenceInHours = differenceInMilliseconds / (1000 * 60 * 60); 
        return differenceInHours; 
    }

    public static void processDifficulity(Fullchain chain) {
        ArrayList<Block> blockList = chain.getChain();
        Block lastBlock = blockList.get(blockList.size() - 1);
        Block TBlock = blockList.get(blockList.size() - 1000);
        Timestamp last = lastBlock.set_time();
        Timestamp pre = TBlock.set_time();
        long result = checkDifficulity(pre, last);
        if (result>100){
            chain.setDifficyly(chain.getDifficyly()-1);
        }
        else if (result<100){
            chain.setDifficyly(chain.getDifficyly()+1);
        }
    }

    public static byte[] generateHash(byte[] input) {  
        try {  
            MessageDigest digest = MessageDigest.getInstance("SHA-256");  
 
            byte[] hash = digest.digest(input);  
            return hash; 
        }   
        catch (Exception e) {  
            throw new RuntimeException(e);  
        }  
    }

    public static int generateRandom(){

        Random rand = new Random(); 

        int upperbound = 8388607;
      
        int int_random = rand.nextInt(upperbound);

        return int_random;

     }

    public static String HashToStr(byte[] bytes){
        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            hexString.append(String.format("%02X", b));
        }
        return hexString.toString();
        
    }

    public static byte[] StrToHash(String hexString) {
        int len = hexString.length();
        byte[] data = new byte[len / 2];
    
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hexString.charAt(i), 16) << 4)
                               + Character.digit(hexString.charAt(i + 1), 16));
        }
    
        return data;
        
    }

    public static String KeyToStr(byte[] bytes){

        return Base64.getEncoder().encodeToString(bytes);
    }

    public static byte[] StrToKey(String hexString) {

        return Base64.getDecoder().decode(hexString);
    }


    public static void main(String[] args){
        
        
        KeyPairGenerator g = null;
        try {
            g = KeyPairGenerator.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        try {
            g.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        } catch (InvalidAlgorithmParameterException e) {
            
            e.printStackTrace();
        }
        KeyPair keypair = g.generateKeyPair();
        PublicKey publicKey = keypair.getPublic();
        PrivateKey privateKey = keypair.getPrivate(); 
        
        Signature ecdsaSign = null;
        byte[] signature= null;
        try {
            ecdsaSign = Signature.getInstance("SHA256withECDSA");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        try {
            ecdsaSign.initSign(privateKey);
        } catch (InvalidKeyException e) {
            
            e.printStackTrace();
        }
        try {
            ecdsaSign.update("plaintext".getBytes("UTF-8"));
        } catch (SignatureException e) {
            
            e.printStackTrace();
        } catch (UnsupportedEncodingException e) {
            
            e.printStackTrace();
        }
        try {
            signature = ecdsaSign.sign();
        } catch (SignatureException e) {
            
            e.printStackTrace();
        }




        KeyPairGenerator g3 = null;
        try {
            g3 = KeyPairGenerator.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        try {
            g3.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        } catch (InvalidAlgorithmParameterException e) {
            
            e.printStackTrace();
        }
        KeyPair keypair3 = g3.generateKeyPair();
        PublicKey publicKey3 = keypair3.getPublic();
        

        System.out.println(Help.KeyToStr(publicKey.getEncoded()));
        System.out.println(Help.KeyToStr(publicKey3.getEncoded()));
        
        

        String key= Help.KeyToStr(publicKey.getEncoded());
        
        Signature ecdsaVerify = null;
        try {
            ecdsaVerify = Signature.getInstance("SHA256withECDSA");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        

        EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(Help.StrToKey(key));

        KeyFactory keyFactory = null;
        try {
            keyFactory = KeyFactory.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        PublicKey publicKey2 = null;
        try {
            publicKey2 = keyFactory.generatePublic(publicKeySpec);
        } catch (InvalidKeySpecException e) {
            
            e.printStackTrace();
        }

        System.out.println(Help.KeyToStr(publicKey2.getEncoded()));

        try {
            ecdsaVerify.initVerify(publicKey2);
        } catch (InvalidKeyException e) {
            
            e.printStackTrace();
        }
        try {
            ecdsaVerify.update("plaintext".getBytes("UTF-8"));
        } catch (SignatureException e) {
            
            e.printStackTrace();
        } catch (UnsupportedEncodingException e) {
            
            e.printStackTrace();
        }
        boolean result = false;
        try {
            result = ecdsaVerify.verify(signature);
        } catch (SignatureException e) {
            
            e.printStackTrace();
        }
        System.out.println(result);

    }

    public static double calculateReward(double a, double b) {
        int numIncreases = (int) (a / 10000);
        
        b /= Math.pow(2, numIncreases);
        
        return b;
    }

    public static PrivateKey recoverPrivateKey(String privateString){
        EncodedKeySpec privateKeySpec = new PKCS8EncodedKeySpec(Help.StrToKey(privateString));
        KeyFactory keyFactory = null;
        try {
            keyFactory = KeyFactory.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }
        PrivateKey privateKey = null;
        try {
            privateKey = keyFactory.generatePrivate(privateKeySpec);
        } catch (InvalidKeySpecException e) {
            e.printStackTrace();
        }
        return privateKey;
    }

    public static PublicKey recoverPublicKey(String publicString){
        EncodedKeySpec publicKeySpec = new X509EncodedKeySpec(Help.StrToKey(publicString));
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
        return publicKey;
    }

    public static byte[] Combine2Byte(byte[] first, byte[] second){
        byte[] allByteArray = new byte[first.length + second.length];
        ByteBuffer buff = ByteBuffer.wrap(allByteArray);
        buff.put(first);
        buff.put(second);
        

        return buff.array();
    }

    public static byte[] Combine3Byte(byte[] first, byte[] second, byte[] third){
        byte[] allByteArray = new byte[first.length + second.length + third.length];
        ByteBuffer buff = ByteBuffer.wrap(allByteArray);
        buff.put(first);
        buff.put(second);
        buff.put(third);
        return buff.array();
    }

    public static KeyPair GenerateKeyPair(){
        KeyPairGenerator keyPairGen = null;
        try {
            keyPairGen = KeyPairGenerator.getInstance("EC");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        try {
            keyPairGen.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
        } catch (InvalidAlgorithmParameterException e) {
            
            e.printStackTrace();
        }
        return keyPairGen.generateKeyPair();
        
    }
    
    public static byte[] getSig(byte[] raw, PrivateKey privKey){
        Signature ecdsaSign = null;
        byte[] signature= null;
        try {
            ecdsaSign = Signature.getInstance("SHA256withECDSA");
        } catch (NoSuchAlgorithmException e) {
            
            e.printStackTrace();
        }
        try {
            ecdsaSign.initSign(privKey);
        } catch (InvalidKeyException e) {
            
            e.printStackTrace();
        }
        try {
            ecdsaSign.update(raw);
        } catch (SignatureException e) {
            
            e.printStackTrace();
        } 
        try {
            signature = ecdsaSign.sign();
        } catch (SignatureException e) {
            
            e.printStackTrace();
        }

        return signature;

    }
    
}
