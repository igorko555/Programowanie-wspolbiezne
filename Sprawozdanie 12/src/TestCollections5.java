import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;

public class TestCollections5 {

	public static void main(String[] args) {
		ConcurrentHashMap<Integer, String> map = new ConcurrentHashMap<>();
		map.put(1, "one");
		map.put(2, "two");
		KeySetView<Integer, String> view = map.keySet();
		System.out.println("Map : " + map);
		System.out.println("View: " + view);
		view.remove(1);
		System.out.println("Map : " + map);
		System.out.println("View: " + view);
		System.out.println("MappedValue: " + view.getMappedValue());
		view.add(3);
		System.out.println("Map : " + map);
		System.out.println("View: " + view);
	}

}
