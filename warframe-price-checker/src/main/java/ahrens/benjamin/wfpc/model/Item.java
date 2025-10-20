package ahrens.benjamin.wfpc.model;

import java.util.Date;

import org.bson.codecs.pojo.annotations.BsonProperty;
import org.bson.types.ObjectId;

public class Item {

	private ObjectId id;

	@BsonProperty("name")
	private String name;
	
	@BsonProperty("price")
	private double price;

	@BsonProperty("url")
	private String url;
	@BsonProperty("lastUpdated")
	private Date lastUpdated;
	
	
	public Item() {
	}
	
	public Item(String name, double price, String url, Date date) {
		setId(id);
		setName(name);
		setPrice(price);
		setUrl(url);
		setLastUpdated(date);
		
	}
	private void setLastUpdated(Date date) {
		lastUpdated = date;
		
	}
	public Date getLastUpdated() {
		return lastUpdated;
		
	}
	public ObjectId getId() {
		return id;
	}
	private void setId(ObjectId id) {
		this.id = id;
	}
	public String getName() {
		return name;
	}
	private void setName(String name) {
		this.name = name;
	}
	public double getPrice() {
		return price;
	}
	private void setPrice(double price) {
		this.price = price;
	}
	public String getUrl() {
		return url;
	}
	private void setUrl(String url) {
		this.url = url;
	}
}
