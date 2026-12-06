package me.vinceh121.wanderer.tools;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;

import me.vinceh121.wanderer.PrototypeRegistry;
import me.vinceh121.wanderer.desktop.audio.OpenAL3DAudio;
import me.vinceh121.wanderer.desktop.audio.OpenALException;

public final class HeadlessLoader {
	private static HeadlessApplication app;

	public static void start() {
		HeadlessLoader.app = new HeadlessApplication(new ApplicationAdapter() {
			@Override
			public void create() {
				// init
				PrototypeRegistry.getInstance();
			}
		});

		try {
			Gdx.audio = new OpenAL3DAudio();
		} catch (OpenALException e) {
			throw new RuntimeException(e);
		}
	}

	public static void stop() {
		app.exit();
	}
}
