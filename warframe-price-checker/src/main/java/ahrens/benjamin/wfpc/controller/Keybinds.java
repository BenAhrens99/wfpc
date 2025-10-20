package ahrens.benjamin.wfpc.controller;


import java.awt.AWTException;
import java.io.IOException;

import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;

import net.sourceforge.tess4j.TesseractException;

public class Keybinds implements NativeKeyListener{
	private Controller c;
	public Keybinds(Controller c){
		this.c = c;
	};
	@Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        //Keybinds, replace with variables to be easily changed.
        switch(NativeKeyEvent.getKeyText(e.getKeyCode())) {
        case "0":
        	System.exit(0);
        //Capture image and process
        case "9":
			try {
				c.getPrices("Warframe");
			} catch (TesseractException | IOException | AWTException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}
			break;
        case"8":
        	try {
				c.db.buildDatabase();
			} catch (IOException e1) {
				e1.printStackTrace();
			}
        }
        
    }
}
