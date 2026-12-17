Feature: Reservation lifecycle
  The API allows employees to create, retrieve, list and cancel room reservations.

  Scenario: Create a valid reservation and return UTC timestamps
    When I create a reservation with generated data
    Then the reservation should be created successfully
    And timestamps should be returned in UTC

  Scenario: Accept the minimum reservation duration of 15 minutes
    When I create a reservation lasting 15 minutes
    Then the reservation should be created successfully

  Scenario: Accept the maximum reservation duration of 4 hours
    When I create a reservation lasting 4 hours
    Then the reservation should be created successfully

  Scenario: Normalize a timestamp with a positive offset to UTC
    When I create a reservation with generated data and a positive UTC offset
    Then the reservation should be created successfully
    And timestamps should be returned in UTC

  Scenario Outline: Reject invalid reservation email
    When I create a reservation with invalid email "<email>"
    Then the reservation should be rejected
    Examples:
      | email        |
      |              |
      | not-an-email |

  Scenario Outline: Reject invalid reservation duration or ordering
    When I create a reservation with invalid interval "<case>"
    Then the reservation should be rejected
    Examples:
      | case         |
      | <15minutes   |
      | >4h          |
      | beforeStart  |
      | equalToStart |

  Scenario: Reject timestamps without an offset
    When I submit a reservation with a dynamically generated timestamp without an offset
    Then the reservation should be rejected

  Scenario Outline: Reject each missing required reservation field
    When I submit a reservation with the following fields
      | roomId    | <roomId>        |
      | email     | <employeeEmail> |
      | startTime | <startTime>     |
      | endTime   | <endTime>       |
    Then the reservation should be rejected
    Examples:
      | roomId  | employeeEmail | startTime | endTime |
      |         | DYNAMIC       | DYNAMIC   | DYNAMIC |
      | DYNAMIC |               | DYNAMIC   | DYNAMIC |
      | DYNAMIC | DYNAMIC       |           | DYNAMIC |
      | DYNAMIC | DYNAMIC       | DYNAMIC   |         |

  Scenario: Prevent overlapping active reservations in the same room
    Given an active reservation exists
    When I create an overlapping reservation in the same room
    Then the reservation should be rejected because of an overlap

  Scenario: Allow adjacent reservations in the same room
    Given an active reservation exists
    When I create an adjacent reservation in the same room
    Then the reservation should be created successfully

  Scenario: Allow overlapping reservations in different rooms
    Given an active reservation exists
    When I create an overlapping reservation in another room
    Then the reservation should be created successfully

#  @serial
  Scenario: List active and cancelled reservations in ascending ID order
    Given an active reservation exists
    And a reservation has been cancelled
    When I request all reservations
    Then the response status should be 200
    And the response should contain both reservations
    And reservations should be ordered by ascending ID

#  @serial
  Scenario: Return an empty list when no reservations exist
    When I request all reservations
    Then the response status should be 200
    And the response should contain an empty list

  Scenario: Retrieve a cancelled reservation by ID
    Given a reservation has been cancelled
    When I retrieve the reservation by ID
    Then the response status should be 200
    And the reservation status should be "CANCELLED"

  Scenario: Cancel an active reservation and keep it retrievable
    Given an active reservation exists
    When I cancel the reservation
    Then the response should be successful
    And the reservation status should be "CANCELLED"
    And the reservation should be marked as cancelled in the system

  Scenario: Repeating cancellation succeeds without changing state
    Given a reservation has been cancelled
    When I cancel the same reservation again
    Then the response should be successful
    And the reservation status should remain "CANCELLED"


  Scenario: Retrieving a missing reservation returns not found
    When I retrieve reservation ID 999
    Then the response status should be 404


  Scenario: Cancelling a missing reservation returns not found
    When I cancel reservation ID 999
    Then the response status should be 404

  Scenario: A cancelled reservation no longer blocks its room
    Given an active reservation exists
    When I cancel the reservation
    And I create a replacement reservation in the same room and interval
    Then the reservation should be created successfully
