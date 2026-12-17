Feature: Meeting room availability
  Availability is evaluated for a requested time interval. Only ACTIVE reservations block a room.

  Scenario: A room with no reservation in the requested interval is available
    When I check availability for a randomly selected room
    Then the room should be available

  Scenario: Availability accepts offset timestamps with a positive offset
    When I check availability for a randomly selected room with a positive UTC offset
    Then the room should be available

  Scenario: An active reservation makes an overlapping interval unavailable
    Given an active reservation exists
    When I check availability for the overlapping interval of the active reservation
    Then the room should not be available

  Scenario: A cancelled reservation does not block availability
    Given a reservation for a randomly selected room has been cancelled
    When I check availability for the interval of the active reservation
    Then the room should be available

  Scenario: Adjacent availability intervals are allowed
    Given an active reservation exists
    When I check availability for the adjacent interval of the active reservation
    Then the room should be available for the adjacent interval

  Scenario Outline: Availability validates interval duration and ordering
    When I check availability with invalid interval "<case>"
    Then the room availability request should be rejected
    Examples:
      | case        |
      | <15minutes  |
      | >4h         |
      | beforeStart |

  Scenario: Availability rejects timestamps without an offset
    When I check availability for a randomly selected room using a timestamp without offset
    Then the room availability request should be rejected

  Scenario: Availability for a missing room returns not found
    When I check availability for a missing room using a dynamically generated interval
    Then the response status should be 404
