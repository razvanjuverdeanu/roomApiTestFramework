Feature: Meeting room discovery
  The API exposes the predefined meeting rooms and their details.

  Scenario: Return all predefined rooms in ascending ID order
    When I request all rooms
    Then the response should contain 3 rooms
    And rooms should be ordered by ascending ID
    And room 1 should be "Atlas" with capacity 4
    And room 2 should be "Orion" with capacity 8
    And room 3 should be "Phoenix" with capacity 12

  Scenario: Retrieve a room by ID
    When I request room ID 1
    Then the room details should be "Atlas", capacity 4, location "Floor 1"

  Scenario: A missing room returns not found
    When I request room ID 999
    Then the response status should be 404
