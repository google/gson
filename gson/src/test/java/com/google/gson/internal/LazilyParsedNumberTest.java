/*
 * Copyright (C) 2015 Google Inc.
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

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;
import static java.util.stream.Collectors.toList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.Test;

public class LazilyParsedNumberTest {
  @Test
  public void testHashCode() {
    LazilyParsedNumber n1 = new LazilyParsedNumber("1");
    LazilyParsedNumber n1Another = new LazilyParsedNumber("1");
    assertThat(n1Another.hashCode()).isEqualTo(n1.hashCode());
  }

  @Test
  public void testEquals() {
    LazilyParsedNumber n1 = new LazilyParsedNumber("1");
    LazilyParsedNumber n1Another = new LazilyParsedNumber("1");
    assertThat(n1.equals(n1Another)).isTrue();
  }

  @Test
  public void testCompareTo() {
    List<LazilyParsedNumber> inputs =
        Stream.of("1", "1.0", "2", "1e6").map(LazilyParsedNumber::new).sorted().collect(toList());
    List<LazilyParsedNumber> expected =
        Stream.of("1", "1.0", "1e6", "2").map(LazilyParsedNumber::new).collect(toList());
    assertThat(inputs).isEqualTo(expected);
  }

  @Test
  public void testJavaSerialization() throws IOException, ClassNotFoundException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ObjectOutputStream objOut = new ObjectOutputStream(out);
    objOut.writeObject(new LazilyParsedNumber("123"));
    objOut.close();

    ObjectInputStream objIn = new ObjectInputStream(new ByteArrayInputStream(out.toByteArray()));
    Number deserialized = (Number) objIn.readObject();
    assertThat(deserialized).isEqualTo(new BigDecimal("123"));
  }

  @Test
  public void testIsValidJsonNumberMatchesRfc8259Regex() {
    Pattern rfc8259Pattern =
        Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][-+]?[0-9]+)?");

    String[] prefixes = {"", "-", "+", "--", " "};
    String[] intParts = {"", "0", "00", "01", "1", "9", "10", "9876543210", "/", ":", "\u0660"};
    String[] fracParts = {"", ".", ".0", ".05", ".99", "..1", "./", ".:", ".\u0660"};
    String[] expParts = {
      "", "e", "E", "e+", "E-", "e0", "E00", "e+1", "E-99", "e+-1", "e1.0", "e/", "e:", "e\u0660"
    };
    String[] suffixes = {"", " ", "a", ".", "e1"};

    // Use nested loops rather than @TestParameterInjector because expanding ~35,000 combinations
    // into individual JUnit test cases adds ~9s of test-runner overhead (vs. <10ms for the loops).
    for (String prefix : prefixes) {
      for (String intPart : intParts) {
        for (String fracPart : fracParts) {
          for (String expPart : expParts) {
            for (String suffix : suffixes) {
              String candidate = prefix + intPart + fracPart + expPart + suffix;
              boolean expected = rfc8259Pattern.matcher(candidate).matches();
              assertWithMessage("isValidJsonNumber(\"%s\")", candidate)
                  .that(LazilyParsedNumber.isValidJsonNumber(candidate))
                  .isEqualTo(expected);
            }
          }
        }
      }
    }
  }
}
