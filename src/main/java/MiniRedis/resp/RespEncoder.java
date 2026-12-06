package MiniRedis.resp;

import java.nio.charset.StandardCharsets;

/**
 * RespEncoder
 */
public class RespEncoder {

    public bytes[] simple(String s){return bytes("+"+s+"\r\n");}
    public bytes[] error(String s){return bytes("-"+s+"\r\n");}
    public bytes[] integer(long n){return bytes(":"+n+"\r\n");}
    public bytes[] bulk(String s){
        if (s != null) {     
            String response = String.format("$%d\r\n%s\r\n",s.length(), s);
            return response.getBytes(StandardCharsets.UTF_8);
        }
        return bytes("$-1\r\n");
    }

}