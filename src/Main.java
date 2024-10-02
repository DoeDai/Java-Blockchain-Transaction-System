public class Main {
  public static void main(String[] args) {
      
    if (args.length != 3) {
      System.out.println("Usage: java Main <integer> <string1> <string2>");
      return;
  }


    int number=54321;
    try {
        number = Integer.parseInt(args[0]);
    } catch (NumberFormatException e) {
        System.out.println("Invalid input. Please provide a valid integer.");
        System.exit(0);
    }
    String pub = args[1];
    String pv = args[2];

    // SimplePeer peer2 = new SimplePeer(number, "Peer 2", "PK2.ser", "PVK2.ser");
    SimplePeer peer2 = new SimplePeer(number, "Peer 2", pub, pv);
    System.out.println(Help.KeyToStr(peer2.user.getRawPK()));
    System.out.println(Help.KeyToStr(peer2.user.getRawPVK()));
    System.out.println(Help.HashToStr(Help.generateHash(peer2.user.getRawPK())));
    
    peer2.startServer();
    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
        peer2.sendQuit();
        peer2.save();
        peer2.user.getChain().showBlockOrdered();
    }));
   
    for (Integer port:Help.conserved){
      if(number==port){
        continue;
      }
      peer2.addSocket(port);
    }
    
    peer2.startMining();
    peer2.keepActive();
    peer2.startPeriodicTask();
    peer2.startPeriodicTask2();
    peer2.startPeriodicTask3();
    if(!Help.conserved.contains(number)){
      peer2.startPeriodicTask4();
    }
    

  }
}
