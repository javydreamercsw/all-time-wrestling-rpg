/*
* Copyright (C) 2026 Software Consulting Dreams LLC
*
* This program is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* This program is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with this program.  If not, see <www.gnu.org>.
*/
package com.github.javydreamercsw.base.audio;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * An entry in the bundled royalty-free entrance theme preset library.
 *
 * @param key unique identifier (e.g. "rock-anthem-01")
 * @param displayName human-readable name shown in the picker UI
 * @param style musical style category
 * @param resourcePath classpath-relative path under static/
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ThemeAudioPreset(
    @JsonProperty("key") String key,
    @JsonProperty("displayName") String displayName,
    @JsonProperty("style") ThemeStyle style,
    @JsonProperty("resourcePath") String resourcePath) {}
