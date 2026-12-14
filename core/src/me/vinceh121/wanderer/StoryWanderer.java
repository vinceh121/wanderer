package me.vinceh121.wanderer;

import java.util.Random;

import org.mozilla.javascript.NativeJavaObject;
import org.mozilla.javascript.Scriptable;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;

import me.vinceh121.wanderer.artifact.AbstractArtifactEntity;
import me.vinceh121.wanderer.artifact.BackpackArtifact;
import me.vinceh121.wanderer.artifact.EnergyArtefact;
import me.vinceh121.wanderer.building.BuildingArtifactEntity;
import me.vinceh121.wanderer.building.Island;
import me.vinceh121.wanderer.building.IslandPrototype;
import me.vinceh121.wanderer.building.LighthousePrototype;
import me.vinceh121.wanderer.character.CharacterDeadEvent;
import me.vinceh121.wanderer.character.CharacterPrototype;
import me.vinceh121.wanderer.character.CharacterW;
import me.vinceh121.wanderer.clan.Clan;
import me.vinceh121.wanderer.entity.NavigationWaypoint;
import me.vinceh121.wanderer.entity.Prop;
import me.vinceh121.wanderer.event.Event;
import me.vinceh121.wanderer.input.Input;
import me.vinceh121.wanderer.input.InputListenerAdapter;
import me.vinceh121.wanderer.story.Chapter;
import me.vinceh121.wanderer.story.Part;
import me.vinceh121.wanderer.story.StoryBook;
import me.vinceh121.wanderer.ui.ObjectivesView;

public class StoryWanderer extends Wanderer {
	private static FileHandle STORY_SCRIPTS_ROOT;
	private ObjectivesView objectivesView;
	private StoryBook storyBook;
	private Chapter chapter;
	private Part part;

	public StoryWanderer(final ApplicationMultiplexer applicationMultiplexer) {
		super(applicationMultiplexer);
	}

	@Override
	public void create() {
		super.create();
		StoryWanderer.STORY_SCRIPTS_ROOT = Gdx.files.internal("story"); // FIXME this could and should be purely static
		this.objectivesView = new ObjectivesView();
		this.objectivesView.setVisible(false);
		this.objectivesView.align(Align.center);
		this.getGraphicsManager().getStage().addActor(this.objectivesView);

		this.getInputManager().addListener(new InputListenerAdapter(0) {
			@Override
			public boolean inputDown(final Input in) {
				if (in == Input.SHOW_OBJECTIVES) {
					StoryWanderer.this.objectivesView.setVisible(true);
					return true;
				}

				return false;
			}

			@Override
			public boolean inputUp(final Input in) {
				if (in == Input.SHOW_OBJECTIVES) {
					StoryWanderer.this.objectivesView.setVisible(false);
					return true;
				}

				return false;
			}
		});

		this.eventDispatcher.addEventListener(CharacterDeadEvent.TYPE, e -> {
			// TODO display lose screen
		});

		///// GAMEPLAY

//		final Random islandRng = new Random(69420L);
//		for (int i = 0; i < 300; i++) {
//			final float spread = 9000;
//			final Vector3 pos = new Vector3(islandRng.nextFloat() * spread, -160, islandRng.nextFloat() * spread)
//					.add(-7740 - spread / 2, 0, -5890 - spread / 2);
//			final Quaternion rot = new Quaternion(Vector3.Y, islandRng.nextFloat() * 360f);
//
//			final Prop isl = new Prop(this, PrototypeRegistry.getInstance().get("rock" + (islandRng.nextInt(7) + 1)));
//			isl.setTranslation(pos);
//			isl.rotate(rot);
//			this.addEntity(isl);
//		}

		final BackpackArtifact backpack = new BackpackArtifact(this);
		backpack.setTranslation(-5, 34, 10);
		this.addEntity(backpack);

		final LighthousePrototype lighthouseArtifactPrototype = PrototypeRegistry.getInstance().get("j_lighthouse01");

		for (int i = 0; i < 3; i++) {
			final AbstractArtifactEntity artifactEntity = new BuildingArtifactEntity(this, lighthouseArtifactPrototype);
			artifactEntity.setTranslation(5, 34, 4 * i + 10);
			this.addEntity(artifactEntity);
		}

		final EnergyArtefact energyEntity = new EnergyArtefact(this);
		energyEntity.setTranslation(2, 34, 10);
		this.addEntity(energyEntity);

		this.playerClan = new Clan();
		this.playerClan.setColor(Color.BLUE);
		this.playerClan.setName("player clan");
		this.playerClan.setMaxEnergy(100);
		this.playerClan.setEnergy(50);
		this.clans.add(this.playerClan);

		final IslandPrototype firstIsland = PrototypeRegistry.getInstance().get("first_island");
		final Island island = new Island(this, firstIsland);
		island.setTranslation(-7740, -160, -5890);
		this.addEntity(island);
		this.playerClan.addMember(island);

		final CharacterPrototype johnPrototype = PrototypeRegistry.getInstance().get("goliath");

		final CharacterW john = new CharacterW(this, johnPrototype);
		john.setSymbolicName("player");
		john.setBeltSize(5);
		john.setTranslation(0.1f, 50f, 0.1f);
		john.setTranslation(-7740, -100, -5890);

		this.itemBar.setCharacter(john);

		this.playerClan.addMember(john);
		this.addEntity(john);

		this.setPlayerClan(this.playerClan);

		this.controlEntity(john);

		final NavigationWaypoint way = new NavigationWaypoint(this);
		way.setTranslation(island.getTranslation().cpy().add(50, 0, 50));
		way.setEnabled(true);
		way.setLabel("1");
		this.addEntity(way);

		// BY CALLER

		this.startStory("singleplayer", 0, 0);
	}

	@Override
	public void resize(final int width, final int height) {
		super.resize(width, height);
		this.objectivesView.setX(width / 2);
		this.objectivesView.setY(height - 60);
	}

	public void startStory(final String name, final int chapter, final int part) {
		final Scriptable exports = this.getScriptManager()
				.loadModule(StoryWanderer.STORY_SCRIPTS_ROOT.child(name + ".js"), StoryWanderer.STORY_SCRIPTS_ROOT);
		this.storyBook = (StoryBook) ((NativeJavaObject) exports.get("storyBook", exports)).unwrap();
		this.chapter = this.storyBook.getChapters().get(chapter);
		this.part = this.chapter.getParts().get(part);

		this.objectivesView.setTitle(this.part.getTitle());
		this.objectivesView.setObjectives(this.part.getObjectives());

		this.part.addEventListener("objectiveCompleted", this::onObjectiveCompleted);
		this.flushEntityQueue(); // FIXME shouldn't be here
		this.part.getPartStart().run();
	}

	private void onObjectiveCompleted(final Event e) {
		this.objectivesView.setObjectivesCompleted(this.part.getObjectivesCompleted());
	}

	public StoryBook getStoryBook() {
		return this.storyBook;
	}

	public Chapter getChapter() {
		return this.chapter;
	}

	public Part getPart() {
		return this.part;
	}
}
