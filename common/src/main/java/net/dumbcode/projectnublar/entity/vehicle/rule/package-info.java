/**
 * The pure rules of the vehicles: plain values and functions with no world access, so unit tests
 * check them without a game. This package names classes of the JDK only.
 *
 * <p>{@code VehicleHandling} holds the values of one kind of vehicle. {@code CarModel} drives a
 * {@code CarState} by one tick from a {@code CarInput}. {@code SlipstreamRule} says when a car is
 * close enough behind another one. The other classes are the maths of single jobs: the body on its
 * springs, the car on uneven ground, the boxes of its outline, its sounds and its wipers.
 */
package net.dumbcode.projectnublar.entity.vehicle.rule;
