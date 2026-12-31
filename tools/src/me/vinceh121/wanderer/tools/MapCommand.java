package me.vinceh121.wanderer.tools;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Callable;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import me.vinceh121.n2ae.script.ClassCommandCall;
import me.vinceh121.n2ae.script.ICommandCall;
import me.vinceh121.n2ae.script.NOBClazz;
import me.vinceh121.n2ae.script.SelCommandCall;
import me.vinceh121.n2ae.script.tcl.TCLParser;
import me.vinceh121.wanderer.JsonUtils;
import me.vinceh121.wanderer.MapW;
import me.vinceh121.wanderer.building.Island;
import me.vinceh121.wanderer.building.Lighthouse;
import me.vinceh121.wanderer.character.CharacterW;
import me.vinceh121.wanderer.clan.Amicability;
import me.vinceh121.wanderer.clan.Clan;
import me.vinceh121.wanderer.entity.AbstractEntity;
import me.vinceh121.wanderer.entity.Prop;
import me.vinceh121.wanderer.entity.plane.FireMissilePlane;
import me.vinceh121.wanderer.entity.plane.MachineGunPlane;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "map", description = { "Converts PN map fragments to Wanderer map fragments" })
public class MapCommand implements Callable<Integer> {
	@Option(names = { "-i", "--input" }, required = true)
	private File input;

	@Option(names = { "-o", "--output" }, required = true)
	private File output;

	@Option(names = { "-m", "--model" }, required = true)
	private File model;

	private Clan currentClan;

	private final Map<String, Prototype> prototypes = new HashMap<>();

	@Override
	public Integer call() throws Exception {
		final ObjectMapper mapper = JsonUtils.MAPPER;

		for (Entry<String, ? extends Class<? extends AbstractEntity>> entry : List.of(
				Map.entry("assets/prototypes/lighthouses.json", Lighthouse.class),
				Map.entry("assets/prototypes/islands.json", Island.class),
				Map.entry("assets/prototypes/characters.json", CharacterW.class),
				Map.entry("assets/prototypes/machinegunPlanes.json", MachineGunPlane.class),
				Map.entry("assets/prototypes/firemissilePlanes.json", FireMissilePlane.class),
				Map.entry("assets/prototypes/props.json", Prop.class))) {
			final ObjectNode node = (ObjectNode) mapper.readTree(Files.readAllBytes(Path.of(entry.getKey())));

			for (Entry<String, JsonNode> property : node.properties()) {
				this.prototypes.put(property.getKey(),
						new Prototype(entry.getValue(), (ObjectNode) property.getValue()));
			}
		}

		final Map<String, String> aliases = mapper.readValue(
				Files.readAllBytes(Path.of(".", "assets", "prototypes", "aliases.json")),
				new TypeReference<Map<String, String>>() {
				});

		for (final String alias : aliases.keySet()) {
			this.prototypes.put(alias, this.prototypes.get(aliases.get(alias)));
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

		JsonUtils.SAVE_MAPPER.writeValue(this.output, map);

		return 0;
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
						(float) cmdClass.getArguments()[1], (float) cmdClass.getArguments()[2], 0));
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

			while (iterator.hasNext()) {
				final ICommandCall cmdCall = iterator.next();

				if (cmdCall instanceof SelCommandCall selCall && selCall.getPath().equals("..")) {
					return;
				}
			}

			return;
		} else {
			System.out.println("%s %s".formatted(prototypeKey, symbolicName));
		}

		final Prototype prototype = this.prototypes.get(prototypeKey);
		final ObjectNode entityState = JsonUtils.SAVE_MAPPER.createObjectNode();
		entityState.put("@class", prototype.cls().getCanonicalName());
		entityState.put("prototype", prototypeKey);

		final Matrix4 transform = new Matrix4();

		while (iterator.hasNext()) {
			final ICommandCall cmdCall = iterator.next();

			if (cmdCall instanceof SelCommandCall selCall && selCall.getPath().equals("..")) {
				break;
			}

			final ClassCommandCall cmdClass = (ClassCommandCall) cmdCall;

			switch (cmdClass.getPrototype().getName()) {
			case "setposition":
				transform.setTranslation((float) cmdClass.getArguments()[0], (float) cmdClass.getArguments()[1],
						(float) cmdClass.getArguments()[2]);
				break;
			case "setdirection":
				final Vector3 direction = new Vector3((float) cmdClass.getArguments()[0],
						(float) cmdClass.getArguments()[1], (float) cmdClass.getArguments()[2]).nor();
//				assert direction.isUnit() || direction.isZero() : "Direction vector %s isn't unit".formatted(direction);

				transform.rotateTowardDirection(direction, Vector3.Y).rotate(Vector3.X, -90).rotate(Vector3.Y, 180);
				break;
			case "setsymbolicname":
				entityState.put("symbolicName", (String) cmdClass.getArguments()[0]);
				break;
			default:
				System.out.print("U");
				break;
			}

			System.out.println("\t" + cmdClass.getPrototype().getName());
		}

		entityState.putPOJO("transform", transform);

		map.getEntities().add(entityState);
	}

	private record Prototype(Class<? extends AbstractEntity> cls, ObjectNode node) {
	}
}
