package src.main.java.MiniRedis.server;

import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.SocketChannel;
import java.util.ArrayDeque;
import java.util.Deque;
import java.io.IOException;
/**
 * Connection
 */
public class Connection {
    private final int BUFFER_CAPACTIY=64*1024;
    private final int BUFFER_MAX_CAPACITY=4*1024*1024;
    private SocketChannel socketChannel;
    private SelectionKey key;
    private ByteBuffer inputBuffer;
    private boolean closed ;
    private boolean closeAfterWrite =false;
    private Deque<ByteBuffer> outputDeque;

    public Connection(SocketChannel socketChannel,SelectionKey key){
        this.socketChannel = socketChannel;
        this.key = key;
        this.inputBuffer = ByteBuffer.allocate(BUFFER_CAPACTIY); 
        this.outputDeque = new ArrayDeque<>();
    }
    public SocketChannel getSocketChannel(){
        return this.socketChannel;
    }
    public boolean hasPendingWrites(){
        return !this.outputDeque.isEmpty();     
    }
    public ByteBuffer peekResponse(){
        return this.outputDeque.peekFirst();
    }
    public ByteBuffer getInputBuffer(){
        return this.inputBuffer;
    }
    public SelectionKey getSelectionKey(){
        return this.key;
    }
    public void setCloseAfterWrite(boolean b){
        closeAfterWrite = b;
    
    }
    public boolean getCloseAfterWrite(){
        return closeAfterWrite;
    }

    public void setSelectionKey(SelectionKey key){
        this.key = key;
    }
    public boolean isClosed(){
        return this.closed;
    }
    public void queueResponse(ByteBuffer buf){
        if(buf != null && buf.hasRemaining()){
            this.outputDeque.addLast(buf);
        }
        return;
    }
    public boolean gorwInputBuffer(){
        int oldCapacity = this.inputBuffer.capacity(); 
        if(oldCapacity >BUFFER_MAX_CAPACITY){
            return false;
        }
       ByteBuffer newBuffer = ByteBuffer.allocate(oldCapacity*2);
       this.inputBuffer.flip();
       newBuffer.put(this.inputBuffer);
       this.inputBuffer = newBuffer;
       return true;
    }
    public void pollResponse(){
        //to remove the response from queue
        this.outputDeque.pollFirst();
        return;
    }

    public void close(){
        if(closed){
            return;
        }
        this.closed = true;
        try {
            if(this.socketChannel != null){
                this.socketChannel.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        if(this.key!= null){
            this.key.cancel();
        }
        this.outputDeque.clear();
        
        return ;
    }

    
}