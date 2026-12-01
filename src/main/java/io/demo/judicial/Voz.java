package io.demo.judicial;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Voz (descriptor) of a {@link Sumario}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Voz implements Serializable {
	private static final long serialVersionUID = 1L;
	private String name;
}
