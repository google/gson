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

package com.google.gson.internal;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;

/** Internal-only APIs of {@link Gson} available only to other classes in this library. */
public abstract class GsonInternalAccess {
  // Suppress warnings because field is initialized by `Gson` class during class loading
  // (and therefore should be thread-safe), and any usage appears after `Gson` was loaded
  @SuppressWarnings({"ConstantField", "NonFinalStaticField"})
  public static volatile GsonInternalAccess INSTANCE;

  /**
   * Returns the type adapter the factory lookup would select for {@code type}, as far as it is not
   * created by reflection.
   *
   * <p>Adapters created by factories before the reflective factory are returned normally, with the
   * usual caching, and failures of those factories propagate unchanged. If only the reflective
   * factory could handle {@code type}, then:
   *
   * <ul>
   *   <li>With {@code allowReflective == false} this method returns {@code null} without creating
   *       the reflective adapter, so the caller can fall back to the adapter for the declared type
   *       and creation failures of the reflective adapter are not triggered needlessly.
   *   <li>With {@code allowReflective == true} the reflective adapter is created and returned, and
   *       its creation failures propagate; this behaves like {@link Gson#getAdapter(TypeToken)}.
   * </ul>
   */
  public abstract <T> TypeAdapter<T> getOptionallyReflectiveAdapter(
      Gson gson, TypeToken<T> type, boolean allowReflective);
}
