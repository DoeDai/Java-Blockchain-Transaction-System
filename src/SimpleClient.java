import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.TimeUnit;

public class SimpleClient {
    public static void main(String[] args) {
        int port1 = 12345;
        int port2 = 54321;
        int port3 = 9876;
        

        // SimplePeer peer1 = new SimplePeer(port1, "Peer 1");
        System.out.println("hi");
        SimplePeer peer2 = new SimplePeer(port2, "Peer 2", "PK2.ser", "PVK2.ser");
        

        // peer1.startServer();
        
        peer2.startServer();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            peer2.sendQuit();
            peer2.save();
            peer2.user.getChain().showBlockOrdered();
        }));
        peer2.keepActive();
        peer2.startPeriodicTask();

        // peer2.startThread();
        // peer2.addSocket(port3);
        
        // System.out.println("Height: "+ Integer.toString(peer2.chain.getHeight()));
        // try {
        //     TimeUnit.SECONDS.sleep(5);
        // } catch (InterruptedException e) {
        //     // TODO Auto-generated catch block
        //     e.printStackTrace();
        // }
        // peer2.displayAddresses();
        // try {
        //     TimeUnit.SECONDS.sleep(10);
        // } catch (InterruptedException e) {
        //     // TODO Auto-generated catch block
        //     e.printStackTrace();
        // }
        // peer2.displayAddresses();
        
        peer2.startMining();

        
        // peer1.addSocket(port2);
        
        // // System.out.println(socket.isClosed());
        // peer1.sendAddress(peer1.port);
        // // System.out.println(socket.isClosed());
        // peer1.sendAddress(peer1.port);
    }
}
