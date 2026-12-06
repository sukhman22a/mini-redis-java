package MiniRedis.storage;

import java.util.HashMap;

public class MapStore implements  Store{
    private final HashMap<String,String> map  = new HashMap<>();
    public void set(String key,String value) { map.put(key,value);} 
    public String get(String key){return map.get(key);}
    public boolean delete(String key){return map.remove(key) != null;}
    public boolean exists(String key){ return map.containsKey(key);}

}