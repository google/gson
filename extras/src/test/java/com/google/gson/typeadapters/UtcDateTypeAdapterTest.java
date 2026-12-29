/*
 * Copyright (C) 2011 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.gson.typeadapters;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.Assert.assertThrows;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.Test;

@SuppressWarnings("JavaUtilDate")
public final class UtcDateTypeAdapterTest {
  private final Gson gson =
      new GsonBuilder().registerTypeAdapter(Date.class, new UtcDateTypeAdapter()).create();

  @Test
  public void testLocalTimeZone() {
    Date expected = new Date();
    String json = gson.toJson(expected);
    Date actual = gson.fromJson(json, Date.class);
    assertThat(actual.getTime()).isEqualTo(expected.getTime());
  }

  @Test
  public void testDifferentTimeZones() {
    for (String timeZone : TimeZone.getAvailableIDs()) {
      Calendar cal = Calendar.getInstance(TimeZone.getTimeZone(timeZone));
      Date expected = cal.getTime();
      String json = gson.toJson(expected);
      // System.out.println(json + ": " + timeZone);
      Date actual = gson.fromJson(json, Date.class);
      assertThat(actual.getTime()).isEqualTo(expected.getTime());
    }
  }

  /**
   * JDK 1.7 introduced support for XXX format to indicate UTC date. But Android is older JDK. We
   * want to make sure that this date is parseable in Android.
   */
  @Test
  public void testUtcDatesOnJdkBefore1_7() {
    Gson gson =
        new GsonBuilder().registerTypeAdapter(Date.class, new UtcDateTypeAdapter()).create();
    Date date = gson.fromJson("'2014-12-05T04:00:00.000Z'", Date.class);
    assertThat(date.getTime()).isEqualTo(1417752000000L);
  }

  @Test
  public void testUtcWithJdk7Default() {
    Date expected = new Date();
    SimpleDateFormat iso8601Format =
        new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US);
    iso8601Format.setTimeZone(TimeZone.getTimeZone("UTC"));
    String expectedJson = "\"" + iso8601Format.format(expected) + "\"";
    String actualJson = gson.toJson(expected);
    assertThat(actualJson).isEqualTo(expectedJson);
    Date actual = gson.fromJson(expectedJson, Date.class);
    assertThat(actual.getTime()).isEqualTo(expected.getTime());
  }

  @Test
  public void testFractionalSeconds() {
    assertThat(parse("2024-05-06T07:08:09Z")).isEqualTo(1714979289000L);
    assertThat(parse("2024-05-06T07:08:09.5Z")).isEqualTo(1714979289500L);
    assertThat(parse("2024-05-06T07:08:09.05Z")).isEqualTo(1714979289050L);
    assertThat(parse("2024-05-06T07:08:09.123Z")).isEqualTo(1714979289123L);
    // Digits after the milliseconds are ignored
    assertThat(parse("2024-05-06T07:08:09.123456Z")).isEqualTo(1714979289123L);
    assertThat(parse("2024-05-06T07:08:09.123999999+00:00")).isEqualTo(1714979289123L);
  }

  @Test
  public void testTimeZoneOffsets() {
    for (String offset : new String[] {"+00:00", "+0000", "+00", "-00:00", "-0000", "-00"}) {
      assertThat(parse("2024-05-06T07:08:09" + offset)).isEqualTo(1714979289000L);
    }
    for (String offset : new String[] {"+02:00", "+0200", "+02"}) {
      assertThat(parse("2024-05-06T09:08:09" + offset)).isEqualTo(1714979289000L);
    }
    for (String offset : new String[] {"-03:30", "-0330"}) {
      assertThat(parse("2024-05-06T03:38:09" + offset)).isEqualTo(1714979289000L);
    }
  }

  @Test
  public void testInvalidDates() {
    String[] invalidDates = {
      "2024-05-06T07:08:09.Z",
      "2024-05-06T07:08:09.12a4Z",
      "2024-05-06T07:08:09Z ",
      "2024-05-06T07:08:09Z+02:00",
      "2024-05-06T07:08:09+",
      "2024-05-06T07:08:09+2",
      "2024-05-06T07:08:09+25:00",
      "2024-05-06T07:08:09+02:00Z",
    };
    for (String date : invalidDates) {
      var e = assertThrows(date, JsonParseException.class, () -> parse(date));
      assertThat(e).hasCauseThat().isInstanceOf(ParseException.class);
    }
  }

  private long parse(String date) {
    return gson.fromJson('"' + date + '"', Date.class).getTime();
  }

  @Test
  public void testNullDateSerialization() {
    String json = gson.toJson(null, Date.class);
    assertThat(json).isEqualTo("null");
  }

  @Test
  public void testWellFormedParseException() {
    var e =
        assertThrows(
            JsonParseException.class, () -> gson.fromJson("2017-06-20T14:32:30", Date.class));
    assertThat(e)
        .hasMessageThat()
        .isEqualTo(
            "java.text.ParseException: Failed to parse date ['2017-06-20T14']: 2017-06-20T14");
  }
}
