package com.beniamin.finvista.engagement.dto;

public record HabitStatusResponse(
	int currentStreakDays,
	int longestStreakDays,
	boolean todayLogged,
	String badgeKey,
	String messageEn,
	String messageBn
) {
}
