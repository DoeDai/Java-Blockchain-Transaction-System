public class Miner {
    
    public static Block Mining(Block block, int difficulty) throws InterruptedException {
        boolean validation = block.check_validation(difficulty);
        int count = 0;
        while (!validation){
            
            Thread.sleep(500);

            count+=1;
            block.change_nonce();
            block.BlockHashing();
            validation = block.check_validation(difficulty);

            // System.out.println("///////////////////////////////////////////////////");
            // System.out.println("Count: "+ count);
            // System.out.println("Nounce: "+ block.getNonce());
            // System.out.println("Result: "+ Help.HashToStr(block.getHash()));
            // System.out.println("///////////////////////////////////////////////////");


        }
        return block;
    }
}
