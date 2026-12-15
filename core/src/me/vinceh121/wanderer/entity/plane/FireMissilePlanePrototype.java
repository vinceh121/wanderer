package me.vinceh121.wanderer.entity.plane;

import me.vinceh121.wanderer.Wanderer;
import me.vinceh121.wanderer.entity.AbstractEntity;

public class FireMissilePlanePrototype extends AbstractPlanePrototype {

	@Override
	public AbstractEntity create(final Wanderer game) {
		return new FireMissilePlane(game, this);
	}
}
