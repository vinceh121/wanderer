package me.vinceh121.wanderer.entity;

import java.util.List;

import com.badlogic.gdx.assets.AssetDescriptor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

import me.vinceh121.wanderer.IPrototype;
import me.vinceh121.wanderer.Wanderer;

public class CloudPrototype implements IPrototype {
	private Array<Vector3> points;
	private Color diffuse, ambient, emissive, absorb;
	private float radius, alpha;
	private String texture;

	@Override
	public AbstractEntity create(Wanderer game) {
		return new Cloud(game, this);
	}

	@Override
	public void getAssetsToLoad(List<AssetDescriptor<?>> descriptors) {
		descriptors.add(new AssetDescriptor<>(this.texture, Texture.class));
	}

	public Array<Vector3> getPoints() {
		return points;
	}

	public void setPoints(Array<Vector3> points) {
		this.points = points;
	}

	public Color getDiffuse() {
		return diffuse;
	}

	public void setDiffuse(Color diffuse) {
		this.diffuse = diffuse;
	}

	public Color getAmbient() {
		return ambient;
	}

	public void setAmbient(Color ambient) {
		this.ambient = ambient;
	}

	public Color getEmissive() {
		return emissive;
	}

	public void setEmissive(Color emissive) {
		this.emissive = emissive;
	}

	public Color getAbsorb() {
		return absorb;
	}

	public void setAbsorb(Color absorb) {
		this.absorb = absorb;
	}

	public float getRadius() {
		return radius;
	}

	public void setRadius(float radius) {
		this.radius = radius;
	}

	public float getAlpha() {
		return alpha;
	}

	public void setAlpha(float alpha) {
		this.alpha = alpha;
	}

	public String getTexture() {
		return texture;
	}

	public void setTexture(String texture) {
		this.texture = texture;
	}
}
