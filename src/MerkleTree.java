import java.io.Serializable;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

public class MerkleTree implements Serializable{

    private List<byte[]> leaves;
    private List<byte[]> tree;

    public MerkleTree(List<byte[]> data) {
        this.leaves = data;
        this.tree = new ArrayList<>();
        buildTree();
    }

    public byte[] getRoot() {
        if (tree.isEmpty()) {
            return null;
        }
        return tree.get(tree.size() - 1);
    }

    private void buildTree() {
        if (leaves.isEmpty()) {
            return;
        }

        List<byte[]> currentLevel = new ArrayList<>(leaves);

        while (currentLevel.size() > 1) {
            List<byte[]> nextLevel = new ArrayList<>();
            for (int i = 0; i < currentLevel.size(); i += 2) {
                if (i + 1 < currentLevel.size()) {
                    //System.out.println(i);
                    byte[] mergedHash = calculateMerkleHash(currentLevel.get(i), currentLevel.get(i + 1));
                    nextLevel.add(mergedHash);
                } else {
                    nextLevel.add(currentLevel.get(i));
                }
            }
            currentLevel = nextLevel;
        }

        tree.add(currentLevel.get(0));
    }

    private byte[] calculateMerkleHash(byte[] left, byte[] right) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] data = new byte[left.length + right.length];
            System.arraycopy(left, 0, data, 0, left.length);
            System.arraycopy(right, 0, data, left.length, right.length);
            return digest.digest(data);
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

}
