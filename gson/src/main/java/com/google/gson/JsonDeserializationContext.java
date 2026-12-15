/*
 * Copyright (C) 2008 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.gson;

import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;

/**
 * Context for deserialization that is passed to a custom deserializer during invocation of its
 * {@link JsonDeserializer#deserialize(JsonElement, Type, JsonDeserializationContext)} method.
 *
 * @author Inderjeet Singh
 * @author Joel Leitch
 */
public interface JsonDeserializationContext {

  /**
   * Invokes default deserialization on the specified object. It should never be invoked on the
   * element received as a parameter of the {@link JsonDeserializer#deserialize(JsonElement, Type,
   * JsonDeserializationContext)} method. Doing so will result in an infinite loop since Gson will
   * in-turn call the custom deserializer again.
   *
   * <p>Since {@code Type} is not parameterized by T, this method is not type-safe and should be
   * used carefully. If you are creating the {@code Type} from a {@link TypeToken}, prefer using
   * {@link #deserialize(JsonElement, TypeToken)} instead since its return type is based on the
   * {@code TypeToken} and is therefore more type-safe.
   *
   * @param json the parse tree.
   * @param typeOfT type of the expected return value.
   * @param <T> The type of the deserialized object.
   * @return An object of type typeOfT.
   * @throws JsonParseException if the parse tree does not contain expected data.
   */
  @SuppressWarnings("TypeParameterUnusedInFormals")
  <T> T deserialize(JsonElement json, Type typeOfT) throws JsonParseException;

  /**
   * Invokes default deserialization on the specified object. It should never be invoked on the
   * element received as a parameter of the {@link JsonDeserializer#deserialize(JsonElement, Type,
   * JsonDeserializationContext)} method. Doing so will result in an infinite loop since Gson will
   * in-turn call the custom deserializer again.
   *
   * <p>The default implementation delegates to {@link #deserialize(JsonElement, Type)}.
   *
   * @param json the parse tree.
   * @param typeOfT type of the expected return value.
   * @param <T> The type of the deserialized object.
   * @return An object of type T.
   * @throws JsonParseException if the parse tree does not contain expected data.
   * @since $next-version$
   */
  default <T> T deserialize(JsonElement json, TypeToken<T> typeOfT) throws JsonParseException {
    return deserialize(json, typeOfT.getType());
  }
}
