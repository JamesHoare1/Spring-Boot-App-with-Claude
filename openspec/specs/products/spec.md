# products Specification

## Purpose
Manage a catalogue of products through a JSON REST API at /api/products.

## Requirements

### Requirement: Product representation
A product SHALL be returned as a JSON object with the fields id, name,
description, price and createdAt. Every field SHALL be present in the
response, including description when it has no value (returned as null).
createdAt SHALL be set by the server when the product is created and SHALL
NOT change afterwards.

#### Scenario: Product without a description
- **WHEN** a product is created with no description
- **THEN** the response contains "description": null

### Requirement: Product input validation
Create and update requests SHALL be validated: name is required, not blank,
and at most 200 characters; price is required, greater than zero, with at
most 10 integer digits and 2 decimal places; description is optional and
unbounded. Invalid requests SHALL be rejected with 400 and SHALL NOT change
stored data.

#### Scenario: Blank name and negative price
- **WHEN** a client POSTs {"name":"","price":-1}
- **THEN** the response is 400 with Content-Type application/problem+json
- **AND** the body has title "Invalid request", status 400,
  detail "Request validation failed", instance set to the request path
- **AND** errors contains one message for "name" and one for "price"

### Requirement: Create a product
POST /api/products SHALL create a product from a valid request and return
201 with the created product and a Location header of /api/products/{id}.

#### Scenario: Valid product
- **WHEN** a client POSTs {"name":"Pen","description":"Blue ink","price":1.50}
- **THEN** the response is 201 with a server-assigned id and a createdAt
- **AND** the Location header is /api/products/{id}

### Requirement: List products
GET /api/products SHALL return every product as a JSON array ordered by id
ascending. The list is not paginated.

#### Scenario: Two products exist
- **WHEN** two products have been created
- **THEN** GET /api/products returns both, oldest id first

### Requirement: Get a product
GET /api/products/{id} SHALL return 200 with the product.

#### Scenario: Existing product
- **WHEN** a client GETs the id of an existing product
- **THEN** the response is 200 with that product

### Requirement: Update a product
PUT /api/products/{id} SHALL replace name, description and price with the
values in the request and return 200 with the updated product. A
description omitted from the request SHALL be stored as null. Validation
SHALL apply before the product is looked up.

#### Scenario: Update omitting description
- **WHEN** a client PUTs {"name":"Gel Pen","price":2.25} to an existing product
- **THEN** the response is 200 with name "Gel Pen", price 2.25 and
  description null

### Requirement: Delete a product
DELETE /api/products/{id} SHALL delete the product and return 204 with no body.

#### Scenario: Delete then fetch
- **WHEN** a client deletes an existing product
- **THEN** the response is 204
- **AND** a later GET of that id returns 404

### Requirement: Missing product
GET, PUT and DELETE on an id with no product SHALL return 404 with an
application/problem+json body: type "about:blank", title "Product not
found", status 404, detail "Product {id} does not exist", and instance set
to the request path.

#### Scenario: Unknown id
- **WHEN** a client GETs /api/products/999999 and no such product exists
- **THEN** the response is 404 with title "Product not found"
