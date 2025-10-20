package ahrens.benjamin.wfpc.model;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

import org.bson.Document;
import org.bson.codecs.configuration.CodecRegistries;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.bson.conversions.Bson;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;

import ahrens.benjamin.wfpc.controller.Controller;

public class Database {
	private MongoClient mongoClient;
	private MongoDatabase db;
	private MongoCollection<Item> collection;
	
	
	public Database(String connectionString, String databaseName, String collectionName) {
		CodecRegistry itemCodec = CodecRegistries.fromProviders(PojoCodecProvider.builder().automatic(true).build());
		CodecRegistry codecRegistry = CodecRegistries.fromRegistries(MongoClientSettings.getDefaultCodecRegistry(), itemCodec);
		MongoClientSettings settings = MongoClientSettings.builder().applyConnectionString(new ConnectionString(connectionString)).codecRegistry(codecRegistry).build();
		this.mongoClient = MongoClients.create(settings);
		this.db = mongoClient.getDatabase(databaseName);
		this.collection = db.getCollection(collectionName,Item.class);
	}
	
	
    public boolean insertItems(List<Item> items) {
        try {
            collection.insertMany(items);
            return true;
        } catch (Exception e) {
            System.err.println("Error inserting items: " + e.getMessage());
            return false;
        }
    }
    public Item findItemByName(String name) {
        return collection.find(Filters.eq("name", name)).first();
    }
    
    public boolean updateItemPrice(String itemName, double newPrice) {
        try {
            Bson filter = Filters.eq("name", itemName);
            Bson update = Updates.set("price", newPrice);
            UpdateResult result = collection.updateOne(filter, update);
            //reset the last updated time
            Bson resetDate = Updates.set("lastUpdated", new Date());
            result = collection.updateOne(filter, resetDate);
            return result.getModifiedCount() > 0;
        } catch (Exception e) {
            System.err.println("Error updating item: " + e.getMessage());
            return false;
        }
    }
	
	
	
	public void buildDatabase() throws IOException {
		Controller c = new Controller(this);
		HttpClient client = HttpClient.newHttpClient();
		
		//Get the JSON File with all warframe items from warframe.market
		HttpRequest req = HttpRequest.newBuilder().uri(URI.create("https://api.warframe.market/v1/items")).GET().build();
		HttpResponse<String> response = null;
		List<Item> itemList = new ArrayList<>();
		try {
			response = client.send(req, BodyHandlers.ofString());
		} catch (IOException | InterruptedException e) {
			e.printStackTrace();
		}
		JSONObject everything = new JSONObject(response.body());
		//get the list of items from the JSON file
		JSONArray items = everything.getJSONObject("payload").getJSONArray("items");
		//For each item we will add to the item list and check the price to add to the database, adding the date it was updated as well.
		try (BufferedWriter writer = new BufferedWriter(new FileWriter("item_names.txt"))) {
			for (int i = 0; i < items.length(); i++) {
			        String itemURL = items.getJSONObject(i).getString("url_name");
			        //Filter for only items that will be put into the database, the item must include prime and cannot be a set.
			        if(Pattern.matches("([_a-z]+prime[_a-z]+)(?<!set)", itemURL)) {
				        String itemName = items.getJSONObject(i).getString("item_name");
				        String itemPath = "https://api.warframe.market/v1/items/" + itemURL + "/orders";
				        //Get the URL of the item we will be searching, the Name of the item and the Items URL name
				        writer.write(itemPath + "," + itemName + "," + itemURL);
				        writer.newLine();
				        //For each entry it will be Item name, price, itemURL
				        double price = c.findWFMPrice(itemPath);
				        //Delay added to comply with warframe.markets 3 request per second limit.
				        Thread.sleep(350);
				        Item item = new Item(itemName, price,itemPath, new Date());
				        System.out.println(itemName + " " + price + " " + itemPath);
				        itemList.add(item);
			        }
			 }
			//Delete current list, everything is changing.
			collection.deleteMany(new Document());
			//add newly made list of items
			insertItems(itemList);
		} catch (JSONException | InterruptedException e) {
			e.printStackTrace();
		}
	}
}
