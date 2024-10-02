import java.util.HashMap;
import java.util.Map;

import javafx.util.Pair;

class LimitedSizeHashMap<K, V> extends HashMap<K, V>{
    private final int maxSize;

    public LimitedSizeHashMap(int maxSize) {
        super();
        this.maxSize = maxSize;
    }

    @Override
    public V put(K key, V value) {
        if (size() >= maxSize) {
            removeElementWithEarliestKey();
        }
        return super.put(key, value);
    }

    private void removeElementWithEarliestKey() {
        K earliestKey = null;
        int earliestValue = Integer.MAX_VALUE;
        for (Map.Entry<K, V> entry : entrySet()) {
            Integer value = getValueAsInteger(entry.getKey());
            if (value != null && value < earliestValue) {
                earliestKey = entry.getKey();
                earliestValue = value;
            }
        }
        if (earliestKey != null) {
            remove(earliestKey);
        }
    }

    @SuppressWarnings("unchecked")
    private Integer getValueAsInteger(K key) {
        if (key instanceof Pair) {
            return ((Pair<String, Integer>) key).getValue();
        }
        return null;
    }
}