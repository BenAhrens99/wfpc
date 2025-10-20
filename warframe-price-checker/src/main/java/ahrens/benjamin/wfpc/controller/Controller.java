package ahrens.benjamin.wfpc.controller;

import java.awt.AWTException;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.RECT;

import ahrens.benjamin.wfpc.model.Database;
import ahrens.benjamin.wfpc.model.Item;

import com.sun.jna.platform.win32.WinDef.HWND;

import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.json.JSONArray;
import org.json.JSONObject;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

public class Controller {
	static String tesseractData = "tessData";
	public Database db;
	
	public Controller(Database db) {
		this.db = db;
	};	
	
	
	List<String> itemNames = new ArrayList<>();
	public void initalize() throws NativeHookException {
		GlobalScreen.registerNativeHook();
		GlobalScreen.addNativeKeyListener(new Keybinds(this));
	}
	public void getPrices(String title) throws TesseractException, IOException, AWTException {
		Rectangle screenRegion = captureScreen(title);
		BufferedImage img = takeScreenshot(screenRegion);
		String raw = readResults(img);
		List<String> results = matchResults(raw);
		for(String result : results) {
			//check database for items, if the date is too old then req from warframe.market.
			double price = findDatabasePrice(result);
			System.out.println(result + ": " + price);
		}
		
		
	}
	public double findDatabasePrice(String name) {
		try {
		Item currentItem = db.findItemByName(name);
		System.out.println(db.findItemByName(name).getName());
		currentItem.getLastUpdated();
		Calendar c = Calendar.getInstance();
		c.add(Calendar.HOUR_OF_DAY, -1);
		//Find the time an hour ago and check if the item was updated before that
		if(currentItem.getLastUpdated().before(c.getTime())) {
			//if recent enough we pull from my database
			System.out.println("aaaa");
			return currentItem.getPrice();
		}else {
			System.out.println("grrrrr");
			double p = findWFMPrice("https://api.warframe.market/v1/items/" + name.replace(" ", "_").trim().toLowerCase() + "/orders");
			db.updateItemPrice(name, p);
			return p;
		}
		//Only happens if the database has never been created
		}catch(NullPointerException e) {
			return findWFMPrice("https://api.warframe.market/v1/items/" + name.replace(" ", "_").trim().toLowerCase() + "/orders");
		}
	}
	public double findWFMPrice(String url) {
		HttpClient client = HttpClient.newHttpClient();
		HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
		HttpResponse<String> response = null;
		try {
			response = client.send(req, BodyHandlers.ofString());
		} catch (IOException | InterruptedException e) {
			e.printStackTrace();
		}
		JSONObject everything = new JSONObject(response.body());
		//get the list of items from the JSON file
		JSONArray prices = everything.getJSONObject("payload").getJSONArray("orders");
		double plat = 0;
		for(int x = 0; x < 5; x++) {
			//The top of the json file has the highest prices, need to reverse the array to get the true prices.
			JSONObject order = prices.getJSONObject(prices.length() - (x + 2));
			 plat = order.getInt("platinum") + plat;
		}
		plat = plat / 5;
		return plat;
	}
	private Rectangle captureScreen(String windowTitle){
		
		HWND hwnd = User32.INSTANCE.FindWindow(null, windowTitle);
		if (hwnd == null) {
		    System.out.println("Window not found: " + windowTitle);
		}
		
		return getRewardRegion(hwnd);
		
	}
	private BufferedImage takeScreenshot(Rectangle screenRegion) {
        Robot robot = null;
			try {
				robot = new Robot();
			} catch (AWTException e) {
				e.printStackTrace();
			}
				BufferedImage screenshot = robot.createScreenCapture(screenRegion);
				return screenshot;
		
	}
	//Gets the reward text no matter the screen resolution by using a percentage of the client.
	private Rectangle getRewardRegion(HWND hwnd) {
		
        RECT rect = new RECT();
        User32.INSTANCE.GetWindowRect(hwnd, rect);
		// Get the overall width and height of the application
		int windowWidth = rect.right - rect.left;
		int windowHeight = rect.bottom - rect.top;
		// Create the size of the box where reward text will be
		int regionWidth = (int) (windowWidth / 1.8);
		int regionHeight = (int) (windowHeight / 10);

		Rectangle screenRegion = new Rectangle(
				(int)(rect.left + (windowWidth - regionWidth) / 2),
				(int)(rect.top + (windowHeight - regionHeight) / 2.5),
				regionWidth, 
				regionHeight);
		return screenRegion;
	}

	// Find results from the screenshot
	private String readResults(BufferedImage img) throws TesseractException {
		Tesseract t = new Tesseract();
		img = scaled(img);
		img = blackWhite(img);
		t.setOcrEngineMode(3);
		t.setPageSegMode(12);
		t.setVariable("tessedit_char_whitelist", "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz1234567890");
		t.setVariable("tessedit_pageseg_mode", "3");
		t.setVariable("user_defined_dpi", "600");
		t.setDatapath("tessData");
		String raw =  t.doOCR(img);
		return raw;
	}
	
	private List<String> matchResults(String raw) {
		List<String> results = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader("item_names.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
            	line.split(",");
            	itemNames.add(line.split(",")[1]);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
       JaroWinklerSimilarity jaro = new JaroWinklerSimilarity();
	   String result = null;
	   Double highestPossibility = 0.0;
	   System.out.println(raw);
       for(String i : raw.split(" ")) {
    	   for(String item : itemNames) {
    		   Double possibility = jaro.apply(i, item);
			if(possibility > highestPossibility) {
    			   highestPossibility = possibility;
    			   result = item;
    			   // System.out.println(result + ": "+ highestPossibility);
    		   }
    	   }
    	if(highestPossibility >= 0.8) {
			results.add(result);
    	}else {
    	}
    	highestPossibility = 0.0;
       }
	return results;
	}

	private BufferedImage blackWhite(BufferedImage img) {
        BufferedImage blackWhite = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_BYTE_BINARY);
        Graphics2D g2d = blackWhite.createGraphics();
        g2d.drawImage(img, 0, 0, null);
        g2d.dispose();
        return blackWhite;
	}

	private BufferedImage scaled(BufferedImage img) {

		BufferedImage scaled = new BufferedImage(img.getWidth() * 2, img.getHeight() * 2, img.getType());
		Graphics2D g2d = scaled.createGraphics();
		g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2d.drawImage(img, 0, 0, img.getWidth() * 2, img.getHeight() * 2, null);
		g2d.dispose();
		return scaled;
	}
}
	

