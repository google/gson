/*
 * Copyright (C) 2026 Google Inc.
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

import static com.google.common.truth.Truth.assertThat;

import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class JsonDeserializationContextTest {

  @Test
  public void testDeserializeWithTypeTokenDelegatesToTypeMethod() {
    List<String> expected = Arrays.asList("x");
    Type[] received = new Type[1];

    // Custom implementation that only implements the Type method, like code written before the
    // TypeToken overload existed
    JsonDeserializationContext context =
        new JsonDeserializationContext() {
          @Override
          @SuppressWarnings({"unchecked", "TypeParameterUnusedInFormals"})
          public <T> T deserialize(JsonElement json, Type typeOfT) {
            received[0] = typeOfT;
            return (T) expected;
          }
        };

    TypeToken<List<String>> token = new TypeToken<List<String>>() {};
    List<String> result = context.deserialize(JsonNull.INSTANCE, token);

    assertThat(received[0]).isEqualTo(token.getType());
    assertThat(result).isSameInstanceAs(expected);
  }
}
