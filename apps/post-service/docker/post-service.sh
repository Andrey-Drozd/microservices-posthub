#!/usr/bin/env bash

PROFILE=${PROFILE:-prod}

echo "Starting post-service with profile: $PROFILE"

exec java ${JAVA_OPTS:-} -jar /srv/app.jar --spring.profiles.active=$PROFILE
