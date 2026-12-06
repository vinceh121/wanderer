package me.vinceh121.wanderer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;

import me.vinceh121.wanderer.json.WandererJsonModule;

public final class JsonUtils {
	public static final ObjectMapper MAPPER = new ObjectMapper();
	public static ObjectMapper SAVE_MAPPER;

	static {
		WandererJsonModule.registerModules(JsonUtils.MAPPER);
		JsonUtils.MAPPER.enable(JsonParser.Feature.ALLOW_COMMENTS);

		JsonUtils.SAVE_MAPPER = JsonMapper.builder().enable(MapperFeature.USE_STATIC_TYPING).build();
//		SAVE_MAPPER.activateDefaultTyping(BasicPolymorphicTypeValidator.builder().allowIfSubType(new TypeMatcher() {
//			@Override
//			public boolean match(MapperConfig<?> config, Class<?> clazz) {
//				return clazz.getCanonicalName().startsWith("me.vinceh121.wanderer");
//			}
//		})
//			.allowIfSubType(Array.class)
//			.allowIfSubType(Matrix4.class)
//			.allowIfSubType(Quaternion.class)
//			.allowIfSubType(Vector3.class)
//			.build(), DefaultTyping.NON_FINAL, As.PROPERTY);
		WandererJsonModule.registerModules(JsonUtils.SAVE_MAPPER);
		JsonUtils.SAVE_MAPPER.disable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
	}
}
