package me.vinceh121.wanderer.cinematic;

import me.vinceh121.wanderer.Wanderer;
import me.vinceh121.wanderer.entity.AbstractEntity;
import me.vinceh121.wanderer.entity.ILivingEntity;

public class DeathKeyFrame extends ActionKeyFrame {
	public DeathKeyFrame() {
	}

	public DeathKeyFrame(float f) {
		super(f);
	}

	@Override
	public void action(final Wanderer game, final CinematicController controller, final AbstractEntity target,
			final float time) {
		if (target instanceof ILivingEntity living) {
			living.onDeath();
		} else {
			throw new IllegalArgumentException("Trying to apply DeathKeyFrame to non-living entity " + target);
		}
	}
}
