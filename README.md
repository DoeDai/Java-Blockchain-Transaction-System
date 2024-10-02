## Introduction

This is the source code for a blockchain-based transaction system. The system requires moner nodes running in the background to maintain the distributed ledger. In a general blockchain network, the miner's node can initially connect to bootstrapping nodes to start discovering other nodes in the network, bootstrapping nodes in a blockchain network are nodes with fixed addresses, mostly maintained by the blockchain community. In this system, the port numbers 54321 and 9876 are set as the bootstrapping nodes' addresses. To enable miners to run on other port numbers, at least one miner should be active and operating on port number 54321 or 9876. Bootstrapping nodes also have the privilege to store the chain in the User.ser file, while other nodes can only download the chain from the bootstrapping node.

The Wallet application requires users to enter linked public and private keys to log in. The user has to enter keys in pairs enable to the use of the wallet.

Function of four buttons:

Refresh: Get all transactions the user can spend according to the key used for login.

Block: All the blocks contained in the main blockchain.

Explore: Open a dialog that asks the user to enter a block hash, valid block hash will allow the user to view all transactions included in the block. Block hashes are displayed after the Block button is pressed.

Initial: Create a transaction and send it to the connected miner.



## Required library

The code requires an external library javafx-sdk-21.0.2.

JavaFX can be downloaded from: https://gluonhq.com/products/javafx/



## Compile code

javac --module-path <Downloaded JavaFX lib path> --add-modules javafx.controls <filename.java>



## Run miner node

java --module-path <Downloaded JavaFX lib path> --add-modules javafx.controls Main <Port number> <Public key file> <Private key file>

Example:
java --module-path C:\Project\java2\blockchain\JAVA\project\javafx-sdk-21.0.2\lib --add-modules javafx.controls Main 54321 PK2.ser PVK2.ser



## Run Wallet+Explore

java --module-path <Downloaded JavaFX lib path> --add-modules javafx.controls LoginGUI

Then enter the public and private key and the port number of the miner you want to connect to.

## Files
Key Pair 1
PK.ser: Public Key 1
PVK.ser: Private Key 1

Key Pair 2
PK2.ser: Public Key 2
PVK2.ser: Private Key 2

Key Pair 3
PK3ser: Public Key 3
PVK3.ser: Private Key 3

Key Pair 4
PK4.ser: Public Key 4
PVK4.ser: Private Key 4

Key Pair 5
PK5.ser: Public Key 5
PVK5.ser: Private Key 5

User.ser: Used to store the chain, can be downloaded to recreate a new chain

Key.txt: Store the text form of Key Pair 1 and 2, used for login.
