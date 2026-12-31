package me.vinceh121.wanderer.entity;

import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.particles.ParallelArray.FloatChannel;
import com.badlogic.gdx.graphics.g3d.particles.batches.BillboardParticleBatch;
import com.badlogic.gdx.graphics.g3d.particles.renderers.BillboardControllerRenderData;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;

import me.vinceh121.wanderer.Wanderer;

public class Cloud extends AbstractEntity {
	private final CloudPrototype prototype;
	private BillboardControllerRenderData renderData;

	public Cloud(Wanderer game, CloudPrototype cloudPrototype) {
		super(game);

		this.prototype = cloudPrototype;
	}

	private void buildRenderData() {
		
	}

	@Override
	public void render(ModelBatch batch, Environment env) {
		super.render(batch, env);

		if (this.isInvisible()) {
			return;
		}

		ModelBuilder builder = new ModelBuilder();
		builder.create
	}
}
