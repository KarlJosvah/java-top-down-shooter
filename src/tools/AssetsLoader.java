package tools;

import java.io.IOException;
import java.io.InputStream;
import java.io.FileInputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.BufferedInputStream;
import java.io.FileNotFoundException;

import java.util.List;
import java.util.Vector;
import java.util.ArrayList;

import java.nio.charset.StandardCharsets;

import java.awt.FontFormatException;
import java.awt.image.BufferedImage;

import javax.sound.sampled.Clip;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import java.awt.Font;

public class AssetsLoader {

	public static final String IMG_FILE_PATH = "./assets/img/";
	public static final String FONT_FILE_PATH = "./assets/fonts/";
	public static final String TEXT_FILE_PATH = "./assets/text/";
	public static final String CLIP_FILE_PATH = "./assets/sounds/";
	public static final String MAP_FILE_PATH = "./assets/maps/";

// ======================================================================================================================================================

	// In a release, the assets are inside the jar. During the development, they are in the folder of the project.
	private static InputStream open(String path) throws IOException {
		InputStream result = AssetsLoader.class.getResourceAsStream(path.substring(1));
		// Buffered: the sounds need to go back to their start
		return new BufferedInputStream(result == null ? new FileInputStream(path) : result);
	}

// ======================================================================================================================================================

	/**
	 * @throws java.io.IOException
	*/
	public static BufferedImage loadImage(String filePath) throws IOException {
		return Function.openImage(AssetsLoader.IMG_FILE_PATH + filePath);
	}

	/**
	 * @throws java.io.IOException
	*/
	public static BufferedImage loadSaveImg(String filePath) throws IOException {
		return AssetsLoader.loadImage("save_img/" + filePath);
	}

	/**
	 * @throws java.io.IOException
	*/
	public static BufferedImage loadTilesTexture(String filePath) throws IOException {
		return AssetsLoader.loadImage("tiles/" + filePath);
	}

	/**
	 * @throws java.io.IOException
	*/
	public static BufferedImage loadEntitySprites(String filePath) throws IOException {
		return AssetsLoader.loadImage("entity/" + filePath);
	}

// ======================================================================================================================================================

	/**
	 * @throws FileNotFoundException
	 * @throws java.io.IOException
	*/
	public static String[] loadText(String filePath) throws FileNotFoundException, IOException {
		return Function.readAllLines(AssetsLoader.TEXT_FILE_PATH + filePath);
	}

	/**
	 * @throws FileNotFoundException
	 * @throws java.io.FileNotFoundException.IOException
	*/
	public static String[] loadConf(String filePath) throws FileNotFoundException, IOException {
		return AssetsLoader.loadText("conf/" + filePath);
	}

// ======================================================================================================================================================

	/**
	 * @throws java.io.IOException
	*/
	public static List<String> loadMap(String filePath) throws IOException {
		try(BufferedReader file = new BufferedReader(new InputStreamReader(AssetsLoader.open(AssetsLoader.MAP_FILE_PATH + filePath), StandardCharsets.UTF_8))) {
			List<String> result = new ArrayList<String>();
			String line = null;
			while((line = file.readLine()) != null) {
				result.add(line);
			}
			return result;
		}
	}

// ======================================================================================================================================================

	/**
	 * @throws java.awt.FontFormatException
	 * @throws java.io.IOException
	*/
	public static Font loadFont(String filePath, int style, int size) throws FontFormatException, IOException {
		try(InputStream file = AssetsLoader.open(AssetsLoader.FONT_FILE_PATH + filePath)) {
			return Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(style, size);
		}
	}

// ======================================================================================================================================================

	/**
	 * @throws javax.sound.sampled.LineUnavailableException.LineUnavailableException
	 * @throws javax.sound.sampled.UnsupportedAudioFileException.UnsupportedAudioFileException
	 * @throws java.io.FileNotFoundException.IOException
	*/
	public static Clip loadClip(String filePath, double volume) throws LineUnavailableException, UnsupportedAudioFileException, IOException {
		Clip result = null;

		result = AudioSystem.getClip();
		try(InputStream file = AssetsLoader.open(AssetsLoader.CLIP_FILE_PATH + filePath); AudioInputStream inputStream = AudioSystem.getAudioInputStream(file)) {
			result.open(inputStream);
		}

		Function.changeClipVolume(result, volume);

		return result;
	}
}

/*
	String[] fonts = {
		"Android 101.ttf"
		,"Assassin$.ttf"
		,"Azonix.otf"
		,"DragonForcE.ttf"
		,"OptimusPrinceps.ttf"
		,"OptimusPrincepsSemiBold.ttf"
		,"pricedown bl.ttf"
		,"Vampire Wars Italic.ttf"
		,"Vampire Wars.ttf"
	};
*/