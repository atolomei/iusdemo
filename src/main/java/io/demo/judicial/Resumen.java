package io.demo.judicial;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Summary of a {@link Sentencia}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Resumen implements Serializable {
	private String text;
	private String inferenceEngine;
}
