/*
 * Copyright (C) 2022 Google Inc.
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

package com.google.gson.functional;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonIOException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.internal.GsonInternalAccess;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class TypeAdapterRuntimeTypeWrapperTest {
  private static class Base {}

  private static class Subclass extends Base {
    @SuppressWarnings("unused")
    String f = "test";
  }

  private static class Container {
    @SuppressWarnings("unused")
    Base b = new Subclass();
  }

  private static class Deserializer implements JsonDeserializer<Base> {
    @Override
    public Base deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
      throw new AssertionError("not needed for this test");
    }
  }

  /**
   * When custom {@link JsonSerializer} is registered for Base should prefer that over reflective
   * adapter for Subclass for serialization.
   */
  @Test
  public void testJsonSerializer() {
    Gson gson =
        new GsonBuilder()
            .registerTypeAdapter(
                Base.class,
                (JsonSerializer<Base>) (src, typeOfSrc, context) -> new JsonPrimitive("serializer"))
            .create();

    String json = gson.toJson(new Container());
    assertThat(json).isEqualTo("{\"b\":\"serializer\"}");
  }

  /**
   * When only {@link JsonDeserializer} is registered for Base, then on serialization should prefer
   * reflective adapter for Subclass since Base would use reflective adapter as delegate.
   */
  @Test
  public void testJsonDeserializer_ReflectiveSerializerDelegate() {
    Gson gson = new GsonBuilder().registerTypeAdapter(Base.class, new Deserializer()).create();

    String json = gson.toJson(new Container());
    assertThat(json).isEqualTo("{\"b\":{\"f\":\"test\"}}");
  }

  /**
   * When {@link JsonDeserializer} with custom adapter as delegate is registered for Base, then on
   * serialization should prefer custom adapter delegate for Base over reflective adapter for
   * Subclass.
   */
  @Test
  public void testJsonDeserializer_CustomSerializerDelegate() {
    Gson gson =
        new GsonBuilder()
            // Register custom delegate
            .registerTypeAdapter(
                Base.class,
                new TypeAdapter<Base>() {
                  @Override
                  public Base read(JsonReader in) throws IOException {
                    throw new UnsupportedOperationException();
                  }

                  @Override
                  public void write(JsonWriter out, Base value) throws IOException {
                    out.value("custom delegate");
                  }
                })
            .registerTypeAdapter(Base.class, new Deserializer())
            .create();

    String json = gson.toJson(new Container());
    assertThat(json).isEqualTo("{\"b\":\"custom delegate\"}");
  }

  /**
   * When two (or more) {@link JsonDeserializer}s are registered for Base which eventually fall back
   * to reflective adapter as delegate, then on serialization should prefer reflective adapter for
   * Subclass.
   */
  @Test
  public void testJsonDeserializer_ReflectiveTreeSerializerDelegate() {
    Gson gson =
        new GsonBuilder()
            // Register delegate which itself falls back to reflective serialization
            .registerTypeAdapter(Base.class, new Deserializer())
            .registerTypeAdapter(Base.class, new Deserializer())
            .create();

    String json = gson.toJson(new Container());
    assertThat(json).isEqualTo("{\"b\":{\"f\":\"test\"}}");
  }

  /**
   * When {@link JsonDeserializer} with {@link JsonSerializer} as delegate is registered for Base,
   * then on serialization should prefer {@code JsonSerializer} over reflective adapter for
   * Subclass.
   */
  @Test
  public void testJsonDeserializer_JsonSerializerDelegate() {
    Gson gson =
        new GsonBuilder()
            // Register JsonSerializer as delegate
            .registerTypeAdapter(
                Base.class,
                (JsonSerializer<Base>)
                    (src, typeOfSrc, context) -> new JsonPrimitive("custom delegate"))
            .registerTypeAdapter(Base.class, new Deserializer())
            .create();

    String json = gson.toJson(new Container());
    assertThat(json).isEqualTo("{\"b\":\"custom delegate\"}");
  }

  /**
   * When a {@link JsonDeserializer} is registered for Subclass, and a custom {@link JsonSerializer}
   * is registered for Base, then Gson should prefer the reflective adapter for Subclass for
   * backward compatibility (see https://github.com/google/gson/pull/1787#issuecomment-1222175189)
   * even though normally TypeAdapterRuntimeTypeWrapper should prefer the custom serializer for
   * Base.
   */
  @Test
  public void testJsonDeserializer_SubclassBackwardCompatibility() {
    Gson gson =
        new GsonBuilder()
            .registerTypeAdapter(
                Subclass.class,
                (JsonDeserializer<Subclass>)
                    (json, typeOfT, context) -> {
                      throw new AssertionError("not needed for this test");
                    })
            .registerTypeAdapter(
                Base.class,
                (JsonSerializer<Base>) (src, typeOfSrc, context) -> new JsonPrimitive("base"))
            .create();

    String json = gson.toJson(new Container());
    assertThat(json).isEqualTo("{\"b\":{\"f\":\"test\"}}");
  }

  private static class CyclicBase {
    @SuppressWarnings("unused")
    CyclicBase f;
  }

  /** A type which the probing factory is asked about but hands over to the following factories. */
  private static class Probe {}

  private static class ProbeHolder {
    @SuppressWarnings("unused")
    Probe p = new Probe();

    @SuppressWarnings("unused")
    Base b = new Subclass();
  }

  private static class CyclicSub extends CyclicBase {
    @SuppressWarnings("unused")
    int i;

    CyclicSub(int i) {
      this.i = i;
    }
  }

  /**
   * Tests behavior when the type of a field refers to a type whose adapter is currently in the
   * process of being created. For these cases {@link Gson} uses a future adapter for the type. That
   * adapter later uses the actual adapter as delegate.
   */
  @Test
  public void testGsonFutureAdapter() {
    CyclicBase b = new CyclicBase();
    b.f = new CyclicSub(2);
    String json = new Gson().toJson(b);
    assertThat(json).isEqualTo("{\"f\":{\"i\":2}}");
  }

  /**
   * The runtime class of the {@link WildcardType} instances created by the JDK's reflection APIs.
   * It is an internal JDK class whose fields Gson cannot make accessible, see
   * https://github.com/google/gson/issues/3122.
   */
  private static final String WILDCARD_TYPE_IMPL_CLASS_NAME =
      "sun.reflect.generics.reflectiveObjects.WildcardTypeImpl";

  /** A trivial adapter for {@link WildcardType} which never uses reflection. */
  private static final TypeAdapter<WildcardType> WILDCARD_ADAPTER =
      new TypeAdapter<WildcardType>() {
        @Override
        public void write(JsonWriter out, WildcardType value) throws IOException {
          out.value(value == null ? null : value.getTypeName());
        }

        @Override
        public WildcardType read(JsonReader in) throws IOException {
          String ignored = in.nextString();
          return null;
        }
      };

  private static class WildcardTypeHolder {
    @SuppressWarnings("unused")
    List<? extends Number> field;
  }

  private static WildcardType createWildcardType() throws Exception {
    ParameterizedType listOfWildcard =
        (ParameterizedType) WildcardTypeHolder.class.getDeclaredField("field").getGenericType();
    return (WildcardType) listOfWildcard.getActualTypeArguments()[0];
  }

  /**
   * Registering an adapter for the declared type should also be sufficient to serialize values
   * inside arrays, even when the runtime class is a JDK-internal class which Gson cannot reflect
   * over. The reflective adapter for the runtime type is only the third preference and would be
   * discarded anyway, so its creation failure must not escape. See
   * https://github.com/google/gson/issues/3122.
   */
  @Test
  public void testCustomAdapterForDeclaredTypeUsedForArrayElements() throws Exception {
    WildcardType wildcard = createWildcardType();
    assertThat(wildcard.getClass().getName()).isEqualTo(WILDCARD_TYPE_IMPL_CLASS_NAME);
    Gson gson =
        new GsonBuilder().registerTypeAdapter(WildcardType.class, WILDCARD_ADAPTER).create();

    WildcardType[] array = new WildcardType[] {wildcard};
    assertThat(gson.toJson(wildcard, WildcardType.class))
        .isEqualTo("\"? extends java.lang.Number\"");
    assertThat(gson.toJson(array, WildcardType[].class))
        .isEqualTo("[\"? extends java.lang.Number\"]");
  }

  /**
   * Same as {@code testCustomAdapterForDeclaredTypeUsedForArrayElements}, but for the elements of a
   * collection. See https://github.com/google/gson/issues/3122.
   */
  @Test
  public void testCustomAdapterForDeclaredTypeUsedForCollectionElements() throws Exception {
    WildcardType wildcard = createWildcardType();
    Gson gson =
        new GsonBuilder().registerTypeAdapter(WildcardType.class, WILDCARD_ADAPTER).create();

    List<WildcardType> list = Arrays.asList(wildcard);
    Type listType = new TypeToken<List<WildcardType>>() {}.getType();
    assertThat(gson.toJson(list, listType)).isEqualTo("[\"? extends java.lang.Number\"]");
  }

  /**
   * A failure of a user-registered factory for the runtime type must not be silently swallowed:
   * that factory's adapter would have been the first preference, so its error has to propagate.
   */
  @Test
  public void testUserFactoryFailureForRuntimeTypePropagates() throws Exception {
    Class<?> wildcardImplClass = Class.forName(WILDCARD_TYPE_IMPL_CLASS_NAME);
    TypeAdapterFactory failingFactory =
        new TypeAdapterFactory() {
          @Override
          public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
            if (type.getRawType() == wildcardImplClass) {
              throw new IllegalStateException("user factory failed");
            }
            return null;
          }
        };

    Gson gson =
        new GsonBuilder()
            .registerTypeAdapterFactory(failingFactory)
            .registerTypeAdapter(WildcardType.class, WILDCARD_ADAPTER)
            .create();

    List<WildcardType> list = Arrays.asList(createWildcardType());
    Type listType = new TypeToken<List<WildcardType>>() {}.getType();
    IllegalStateException e =
        assertThrows(IllegalStateException.class, () -> gson.toJson(list, listType));
    assertThat(e).hasMessageThat().isEqualTo("user factory failed");
  }

  /**
   * When the delegate is reflective, the reflective adapter for the runtime type is the preferred
   * adapter, so its creation failure must keep failing fast.
   */
  @Test
  public void testReflectiveCreationFailureStillPropagatesWhenDelegateIsReflective()
      throws Exception {
    WildcardType wildcard = createWildcardType();
    Gson gson = new Gson();

    WildcardType[] array = new WildcardType[] {wildcard};
    List<WildcardType> list = Arrays.asList(wildcard);
    Type listType = new TypeToken<List<WildcardType>>() {}.getType();
    assertThrows(JsonIOException.class, () -> gson.toJson(array, WildcardType[].class));
    assertThrows(JsonIOException.class, () -> gson.toJson(list, listType));
  }

  /**
   * When the lookup for a runtime type which only a reflective adapter could handle returns {@code
   * null} while an outer {@code getAdapter} call is in flight, the placeholder which that lookup
   * put into the ongoing call's results must be removed again: the outer call publishes all of its
   * results to the shared adapter cache when it finishes, and publishing the unresolved placeholder
   * would make every later lookup for the runtime type fail with {@link IllegalStateException}. See
   * the review discussion in https://github.com/google/gson/pull/3206.
   */
  @Test
  public void testSkippedReflectiveRuntimeTypeIsNotPublishedDuringOngoingLookup() {
    TypeAdapterFactory probingFactory =
        new TypeAdapterFactory() {
          @Override
          public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
            if (type.getRawType() == Probe.class) {
              // Simulates what TypeAdapterRuntimeTypeWrapper.write does: while the adapter for
              // ProbeHolder is being created, it looks up the adapter for the runtime type
              // Subclass, which only a reflective adapter could handle, so the lookup returns
              // null.
              @SuppressWarnings("unused")
              TypeAdapter<?> ignored =
                  GsonInternalAccess.INSTANCE.getOptionallyReflectiveAdapter(
                      gson, TypeToken.get(Subclass.class), false);
            }
            return null;
          }
        };

    Gson gson = new GsonBuilder().registerTypeAdapterFactory(probingFactory).create();

    // Creating the adapter for ProbeHolder runs the probe while that getAdapter call is in flight;
    // when it finishes it publishes its results, which must not include a placeholder for Subclass.
    @SuppressWarnings("unused")
    TypeAdapter<ProbeHolder> ignored = gson.getAdapter(ProbeHolder.class);
    assertThat(gson.toJson(new ProbeHolder())).isEqualTo("{\"p\":{},\"b\":{\"f\":\"test\"}}");

    // Before the fix the unresolved placeholder for Subclass was published to the shared cache,
    // so this lookup returned it and using it failed with IllegalStateException.
    assertThat(gson.toJson(new Subclass())).isEqualTo("{\"f\":\"test\"}");
  }
}
