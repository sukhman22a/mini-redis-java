package src.main.java.MiniRedis.server;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Deque;
import java.util.Iterator;
import java.util.Set;
import java.net.InetSocketAddress;
import java.util.List;
import src.main.java.MiniRedis.resp.CommandHandler;
import src.main.java.MiniRedis.resp.RespParser;

public class RedisServer {
    
    private final static CommandHandler handler = new CommandHandler();
    private final static RespParser parser= new RespParser();
    private final ServerSocketChannel ssc;
    private final Selector selector ;

    private  void start(int port){
        try {
            ssc =ServerSocketChannel.open();
            selector = Selector.open();
            ssc.bind(new InetSocketAddress(port));
            ssc.configureBlocking(false);
            System.out.println("Server listening on port " + port);

            ssc.register(selector,SelectionKey.OP_ACCEPT);

            while (true) {
                selector.select();
                Set<SelectionKey> selectedKeys = selector.selectedKeys();
                Iterator<SelectionKey> iter = selectedKeys.iterator();
            
                while(iter.hasNext()){
                    SelectionKey key = iter.next();
                    iter.remove();
                    if(!key.isValid()){
                        continue;
                    }
                    try {
                    if(key.isAcceptable()){
                        acceptConnection(key);

                    }
                    if(key.isReadable()){
                        handleRead(key);

                    }
                    if(key.isWritable()){
                        handleWrite(key);
                    }    
                    } catch (IOException e) {
                        e.printStackTrace();
                    }finally{

                    }
                    
        }
    }
            // EventLoop(ssc,selector);
        } catch (Exception e) {
            stop(ssc,selector);
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        int port = args.length>0 ? Integer.parseInt(args[0]) : 6859;
        start(port);
    }


    private void acceptConnection(serverSocketChannel ssc,SelectionKey key) throws IOException{
        SocketChannel channel = ssc.accept();
        if(channel == null) return;
        channel.configureBlocking(false);
        // after connction first operation will be write
        SelectionKey clientKey = channel.register(selector,SelectionKey.OP_READ);
        Connection con = new Connection(channel,clientKey);
        clientKey.attach(con);
        return;
    }
    private void closeConnection(SelectionKey key){
        Connection con = (Connection) key.attachment();
        if(con != null){
            con.close();
        }
        else{
            key.cancel();
        }
        return;
    }
    private void handleRead(SelectionKey key){
        Connection con = (Connection) key.attachment();
        SocketChannel channel = con.getSocketChannel();
        ByteBuffer inpByteBuffer = con.getInputBuffer();

        if(!inpByteBuffer.hasRemaining()){
            boolean grown = con.gorwInputBuffer();
            if(!grown){
                rejectOversizedRequest(con,key);
                return;
            }
            inpByteBuffer = con.getInputBuffer();
        }
        int bytesRead = channel.read(inpByteBuffer);
        
        if(bytesRead == -1){
            con.close();
            return;
            // client disconnected
        }
        if(bytesRead == 0){
            return;
            //no data currently available
        }
        processInput(con);
        if(con.hasPendingWrites){
            enableWrite(key);
        }
    }
    private void rejectOversizedRequest(Connection con,SelectionKey key){
        String errorResponse = "-ERR Request too large";
        ByteBuffer response = ByteBuffer.wrap(errorResponse.getBytes(StandardCharsets.UTF_8));
        con.queueResponse(response);
        con.setCloseAfterWrite(true);
        key.interestOps(key.interestOps() & ~SelectionKey.OP_READ);
        enableWrite(key);
    }
    private void enableWrite(SeleectionKey key){
        if(key.isValid()){
            key.interestOps(key.interestOps() | SelectionKey.OP_WRITE);
        }

    }
    private void processInput(Connection con){
        ByteBuffer buf = con.getInputBuffer();
        
        buf.flip();
        List<String> input;
        while(buf.hasRemaining()){
            input = parser.tryParse(buf);
            if(input == null ){
                break;
            }
            con.queueResponse(handler.execute(input));
        }
        buf.compact();
        return;
    }
    private void handleWrite(SelectionKey key){
        Connection con = (Connection) key.attachment();
        SocketChannel channel = con.getSocketChannel();
        int bytesWritten ;
        ByteBuffer response;
        long writeBudget = 64 * 1024;

        while(con.hasPendingWrites() && writeBudget>0){
            response = con.peekResponse();
            bytesWritten =  channel.write(con.peekResponse());
            if(bytesWritten ==0){
                break;
            }
            writeBudget -= bytesWritten;
            if(!response.hasRemaining()){
                con.pollResponse();
            }
        }if(con.hasPendingWrites()){
            if(con.getCloseAfterWrite()){
                closeConnection(key);
                return;
            }
        }
        if(!con.hasPendingWrites()){
            key.interestOps(key.interestOps() & ~SelectionKey.OP_WRITE);
        }
        return;
    }

    private void stop(ServerSocketChannel ss,Selector s){
        try {
            if(ss != null){
                ss.close();     
            }
            if (s!=null){
                s.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    
}