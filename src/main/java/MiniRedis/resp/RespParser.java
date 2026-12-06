package MiniRedis.resp;

import MiniRedis.resp.CommandHandler;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;

/**
 * RespParser
 */
// it will take client's tcp input and convert it into list so that command
// handler can execute it
public class RespParser {
    private static int MAX_ARGUMENTS=1024;
    private static int MAX_BULK_LENGTH=64*1024*1024;
    private static int MAX_LINE_LENGTH=64;
    
    private static final IncompleteDataException INCOMPLETE = new IncompleteDataException();

    public List<String> tryParse(ByteBuffer buf){
        if(!buf.hasRemaining()) return null;

        int start = buf.position();
        try{
            char initial = (char) (buf.get() & 0xFF);
            if(initial !='*'){
                throw new IllegalArgumentException("Invalid RESP header");
            }
            return parseArray(buf);
        }
        catch (IncompleteDataException e){
            buf.position(start);
            return null;
        }
    }
    private List<String> parseArray(ByteBuffer buf){
        
        int arrayLength = readNumber(buf);
        String argument;
        if(arrayLength<0 || arrayLength>MAX_ARGUMENTS){
            throw new IllegalArgumentException(
                "Invalid Array Length : "+ arrayLength
            );
        }
        List<String> command = new ArrayList<>(arrayLength);
        for (int i=0;i<arrayLength;i++){
            argument = readBulkString(buf);
            command.add(argument);
        }
        return command;


}
    private String readBulkString(ByteBuffer buf){
        if(!buf.hasRemaining()) throw INCOMPLETE;
        char symbol =  (char) (buf.get() & 0xFF);
        if(symbol != '$'){
            throw new IllegalArgumentException(
                "Expected bulk string marker '$'"
            );
        }
        
        int argumentLength = readNumber(buf);
        
        if(argumentLength==-1){
            throw new IllegalArgumentException("Null bulk string is not a valid command argument");
        }
        if(argumentLength<0 || argumentLength>MAX_BULK_LENGTH){
            throw new IllegalArgumentException("invalid BUlk String Length : "+argumentLength);
        }

        String tmp = readTillN(buf,argumentLength);
        return tmp;
    
    }
    
    private String readTillN(ByteBuffer buf,int length){

        if(length<0) throw INCOMPLETE;
        if(length>MAX_BULK_LENGTH){
            throw IllegalArgumentException("BULK STRING large : "+length);
        }
        if(buf.remaining()<2 || buf.remaining() - 2 < length) throw INCOMPLETE;
        
        byte[] data = new byte[length];
        
        buf.get(data); 
        
        char cr = (char)(buf.get() & 0xFF);
        char lf = (char)(buf.get() & 0xFF);
        
        if(cr=='\r' && lf=='\n'){
            return new String(data,StandardCharsets.UTF_8);
        }
        
        throw new IllegalArgumentException("INVALID CRLF");
    }
    private String readLine(ByteBuffer buf){
        StringBuilder s = new StringBuilder();
        char tmp ;
        while(buf.hasRemaining()){
            tmp = (char) (buf.get() & 0xFF );
            if(tmp == '\r'){
                if(!buf.hasRemaining()) throw INCOMPLETE;

                if((char) (buf.get() & 0xFF ) == '\n'){
                    return s.toString();
                }
                throw new IllegalArgumentException("Invalid CRLF");
            }
            s.append(tmp);
            if(s.length()>MAX_LINE_LENGTH){
                throw new IllegalArgumentException("RESP line too long");
            }
        } 
        throw INCOMPLETE;
        
    }
    private int readNumber(ByteBuffer buf){
        String input = readLine(buf);
        if(input.isEmpty()){
            throw new IllegalArgumentException("EMpty Number");
        }        
        try{
            int tmp = Integer.parseInt(input);
            return tmp;
        }
        catch (NumberFormatException e){
            throw new IllegalArgumentException("INvalid Number : "+ input,e);
        }
    }

    private static class IncompleteDataException 
    extends RuntimeException{

        private IncompleteDataException(){
            super(null,null,false,false);
        }

    }

}