package ahrens.benjamin.wfpc;


import com.github.kwhat.jnativehook.NativeHookException;

import ahrens.benjamin.wfpc.controller.Controller;
import ahrens.benjamin.wfpc.model.Database;

public class Main {

	public static void main(String[] args) {
		Database db = new Database("mongodb://localhost:27017", "wfpc", "items");
		Controller  c = new Controller(db);
			try {
				c.initalize();
			} catch (NativeHookException e) {
				e.printStackTrace();
			}}
	
}