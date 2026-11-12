package com.launch.notificationservice.dto.request;

import lombok.Getter;
import lombok.Setter;


public class NotificationRequest {
	@jakarta.validation.constraints.NotNull
	private Long userId;
	@jakarta.validation.constraints.NotNull
	private String channel;
	@jakarta.validation.constraints.NotNull
	private String title;
	@jakarta.validation.constraints.NotNull
	private String message;
	@jakarta.validation.constraints.NotNull
	private String status;
	@jakarta.validation.constraints.NotNull
	private Boolean readFlag;
	public Long getUserId() {
		return userId;
	}
	public void setUserId(Long userId) {
		this.userId = userId;
	}
	public String getChannel() {
		return channel;
	}
	public void setChannel(String channel) {
		this.channel = channel;
	}
	public String getTitle() {
		return title;
	}
	public void setTitle(String title) {
		this.title = title;
	}
	public String getMessage() {
		return message;
	}
	public void setMessage(String message) {
		this.message = message;
	}
	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public Boolean getReadFlag() {
		return readFlag;
	}
	public void setReadFlag(Boolean readFlag) {
		this.readFlag = readFlag;
	}
	
}