package me.vinceh121.wanderer.tools;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.Callable;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Array;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import me.vinceh121.n2ae.script.ClassCommandCall;
import me.vinceh121.n2ae.script.ICommandCall;
import me.vinceh121.n2ae.script.NOBClazz;
import me.vinceh121.n2ae.script.SelCommandCall;
import me.vinceh121.n2ae.script.tcl.TCLParser;
import me.vinceh121.wanderer.JsonUtils;
import me.vinceh121.wanderer.MapW;
import me.vinceh121.wanderer.PrototypeRegistry;
import me.vinceh121.wanderer.clan.Amicability;
import me.vinceh121.wanderer.clan.Clan;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "map", description = { "Converts PN map fragments to Wanderer map fragments" })
public class MapCommand implements Callable<Integer> {
	@Option(names = { "-i", "--input" })
	private File input;

	@Option(names = { "-o", "--output" })
	private File output;

	@Option(names = { "-m", "--model" })
	private File model;

	private Clan currentClan;

	private final Map<String, ObjectNode> prototypes = new HashMap<>();

	@Override
	public Integer call() throws Exception {
		final ObjectMapper mapper = JsonUtils.MAPPER;

		Files.list(Path.of(".", "assets", "prototypes"))
			.filter(p -> !p.getFileName().toString().equals("aliases.json"))
			.map(p -> {
				try {
					return (ObjectNode) mapper.readTree(Files.readAllBytes(p));
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			})
			.forEach(o -> {
				o.fieldNames().forEachRemaining(s -> {
					prototypes.put(s, (ObjectNode) o.get(s));
				});
			});
		;

		final Map<String, String> aliases =
				mapper.readValue(Files.readAllBytes(Path.of(".", "assets", "prototypes", "aliases.json")),
						new TypeReference<Map<String, String>>() {
						});

		for (final String alias : aliases.keySet()) {
			this.prototypes.put(alias, this.prototypes.get(alias));
		}

		final TCLParser parser = new TCLParser();
		parser.setIgnoreUnknownCommands(true);

		final Map<String, NOBClazz> model = mapper.readValue(this.model, new TypeReference<Map<String, NOBClazz>>() {
		});
		parser.setClassModel(model);
		parser.getClassStack().push("nrealworld");

		parser.setCommandCallListener(call -> {
			if (call instanceof ClassCommandCall c) {
				switch (c.getPrototype().getName()) {
				case "createandselclan":
					parser.getClassStack().push("nclan");
					break;
				case "createandselvehiclewithname":
					parser.getClassStack().push("nvehicle");
					break;
				}
			}
		});

		try (final InputStream in = new FileInputStream(this.input)) {
			parser.read(in);
		}

		final Iterator<ICommandCall> iterator = parser.getCalls().iterator();

		final MapW map = new MapW();
		map.setClans(new Array<>());
		map.setEntities(new Array<>());

		while (iterator.hasNext()) {
			if (iterator.next() instanceof ClassCommandCall call) {
				if (call.getPrototype().getName().equals("createandselclan")) {
					this.buildClan(iterator, map);
				} else if (call.getPrototype().getName().equals("createandselvehiclewithname")) {
					this.buildVehicle(iterator, map, call);
				}
			}
		}

		return null;
	}

	private void buildClan(Iterator<ICommandCall> iterator, MapW map) {
		this.currentClan = new Clan();
		map.getClans().add(currentClan);

		while (iterator.hasNext()) {
			final ICommandCall cmdCall = iterator.next();

			if (cmdCall instanceof SelCommandCall selCall && selCall.getPath().equals("..")) {
				return;
			} else if (cmdCall instanceof SelCommandCall selCall && selCall.getPath().equals("../..")) {
				this.currentClan = null;

				return;
			}

			final ClassCommandCall cmdClass = (ClassCommandCall) cmdCall;

			switch (cmdClass.getPrototype().getName()) {
			case "createandselvehiclewithname":
				this.buildVehicle(iterator, map, cmdClass);
				break;
			case "setcurrentenergy":
				this.currentClan.setEnergy((float) cmdClass.getArguments()[0]);
				break;
			case "setbasemaximum":
				this.currentClan.setMaxEnergy((float) cmdClass.getArguments()[0]);
				break;
			case "setfaction":
				final int factionId = (int) cmdClass.getArguments()[0];

				switch (factionId) {
				case 0:
					this.currentClan.setDefaultAmicability(Amicability.FRIENDLY);
					break;
				default:
					System.out.println("Unknown faction ID " + factionId);
					break;
				}
				break;
			case "setclancolor":
				this.currentClan.setColor(new Color((float) cmdClass.getArguments()[0],
						(float) cmdClass.getArguments()[1],
						(float) cmdClass.getArguments()[2],
						0));
				break;
			case "setasuser":
			case "setnoticeenergy":
			case "setenvironment":
			case "setrealname":
				break;
			default:
				System.out.println("Unhandled clan method " + cmdClass);
			}
		}
	}

	private void buildVehicle(Iterator<ICommandCall> iterator, MapW map, ClassCommandCall createCall) {
		final String prototypeKey = (String) createCall.getArguments()[0];
		final String symbolicName = (String) createCall.getArguments()[1];
		
		if (!this.prototypes.containsKey(prototypeKey)) {
			System.out.println("Unknown prototype %s with symbolic name %s".formatted(prototypeKey, symbolicName));
		}

		while (iterator.hasNext()) {
			final ICommandCall cmdCall = iterator.next();

			if (cmdCall instanceof SelCommandCall selCall && selCall.getPath().equals("..")) {
				return;
			}

			final ClassCommandCall cmdClass = (ClassCommandCall) cmdCall;
			
			System.out.println("\t" + cmdClass.getPrototype().getName());
		}
	}
}
