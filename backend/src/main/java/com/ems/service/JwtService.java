package com.ems.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import com.ems.entity.UserAccount;

@Service
public class JwtService {

	private final JwtEncoder jwtEncoder;
	private final String issuer;
	private final Duration tokenLifetime;

	public JwtService(JwtEncoder jwtEncoder,
			@Value("${app.jwt.issuer}") String issuer,
			@Value("${app.jwt.expiration}") Duration tokenLifetime) {
		this.jwtEncoder = jwtEncoder;
		this.issuer = issuer;
		this.tokenLifetime = tokenLifetime;
	}

	public String createAccessToken(UserAccount user) {
		Instant issuedAt = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(user.getEmail())
				.issuedAt(issuedAt)
				.expiresAt(issuedAt.plus(tokenLifetime))
				.claim("userId", user.getId())
				.claim("role", user.getRole().name())
				.claim("tokenVersion", user.getTokenVersion())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public long getTokenLifetimeSeconds() {
		return tokenLifetime.toSeconds();
	}
}