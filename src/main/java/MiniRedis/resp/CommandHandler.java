package MiniRedis.resp;
import MiniRedis.storage.Store;
import src.main.java.MiniRedis.storage.MapStore;
import MiniRedis.resp.RespEncoder;
/**
 * CommandHandler
 */
// it will execute the command return the response in bytes for tcp .
public class CommandHandler {
    private final Store store;
    CommandHandler (Store store){this.store  = store;}
    private final RespEncoder encoder = new RespEncoder();
    
    bytes[] execute(List<String> args){
        if(args.isEmpty()){
            return encoder.error("Empty command");
        }
        String name = args.get(0).toLowerCase();
        switch (name) {
            case ping:
                return encoder.simple("PONG");
                break;
            case set:
                if (args.length !=3){
                    return encoder.error("ERR wrong number of arguments for 'set' command");
                }
                store.set(args.get(1) , args.get(2));
                return encoder.simple("OK");
            case get:
                if(args.length != 2){
                    return encoder.error("ERR wrong number of arguments for 'get' command");
                }
                if (store.exists(args))return encoder.bulk(store.get(args));
                return encoder.bulk();
            case del:
                
                if(args.length <2) return encoder.error("ERR wrong number of arguments for 'del' command");
                int deleted = 0;
                for (int i =0;i<args.size;i++) {
                    if(store.delete(args.get(i)))deleted++;
                }
                return encoder.integer(deleted);
            default:
                return encoder.error(String.format("ERR Unknown Command '%s'",args.get(0) ));
        }
    }
    
}