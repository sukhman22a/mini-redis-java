package MiniRedis.storage;

/**
 * Store
 */
interface Store {
    void set(String key,String value);
    String get(String key);
    boolean delete(String key);
    boolean exists(String key);
}
