 
Feature: Tests the Student Query Service using a REST client. 

Background:
When I construct a REST request with header "x-chenile-auth-user" and value "manager1"

Scenario Outline: Tests out pagination capability
When I construct a REST request with header "x-chenile-tenant-id" and value "<tenantId>"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 2,
	"numRowsInPage": 15
}
"""
Then the http status code is 200
And the top level code is 200
And success is true 
And the REST response key "numRowsReturned" is "15"
And the REST response key "currentPage" is "2"
And the REST response key "maxPages" is "2"
And the REST response key "list[0].row.name" is "Narendra"
And the REST response key "list[0].row.id" is "<pageFirstId>"
And the REST response key "list[14].row.name" is "Vikas"
And the REST response key "list[14].row.id" is "<pageLastId>"

Examples:
| tenantId | pageFirstId | pageLastId |
| tenant1 | 25 | 18 |
| tenant2 | 125 | 118 |

Scenario: Default pagination runs count query and returns exact totals
When I construct a REST request with header "x-chenile-tenant-id" and value "tenant1"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 1,
	"numRowsInPage": 29
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "29"
And the REST response key "currentPage" is "1"
And the REST response key "maxRows" is "30"
And the REST response key "maxPages" is "2"

Scenario: Count-only request returns exact total without rows
When I construct a REST request with header "x-chenile-tenant-id" and value "tenant1"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"countOnly": true,
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 1,
	"numRowsInPage": 29
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "0"
And the REST response key "currentPage" is "1"
And the REST response key "maxRows" is "30"
And the REST response key "maxPages" is "2"

Scenario: Tenant-specific query definition overrides base query for same external name
When I construct a REST request with header "x-chenile-tenant-id" and value "tenant1"
When I POST a REST request to URL "/q/tenant-overridden" with payload
"""
{
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 1,
	"numRowsInPage": 20
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "10"
And the REST response key "maxRows" is "10"
And the REST response key "list[0].row.name" is "Brijesh"
And the REST response key "list[0].row.id" is "30"

Scenario: Tenant without query override falls back to base query definition
When I construct a REST request with header "x-chenile-tenant-id" and value "tenant2"
When I POST a REST request to URL "/q/tenant-overridden" with payload
"""
{
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 1,
	"numRowsInPage": 20
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "20"
And the REST response key "maxRows" is "30"
And the REST response key "list[0].row.name" is "Akash"
And the REST response key "list[0].row.id" is "105"

Scenario: Tenant-specific query override uses default tenant when header missing
When I POST a REST request to URL "/q/tenant-overridden" with payload
"""
{
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 1,
	"numRowsInPage": 20
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "10"
And the REST response key "maxRows" is "10"
And the REST response key "list[0].row.name" is "Brijesh"
And the REST response key "list[0].row.id" is "30"

Scenario: Tenant-specific query override uses default tenant when header is empty
When I construct a REST request with header "x-chenile-tenant-id" and value ""
When I POST a REST request to URL "/q/tenant-overridden" with payload
"""
{
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	],
	"pageNum": 1,
	"numRowsInPage": 20
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "10"
And the REST response key "maxRows" is "10"
And the REST response key "list[0].row.name" is "Brijesh"
And the REST response key "list[0].row.id" is "30"

Scenario: Unknown tenant does not fall back to default tenant
When I construct a REST request with header "x-chenile-tenant-id" and value "missing"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"name": "ja"
	}
}
"""
Then the http status code is 500
And the top level code is 500
And success is false

Scenario Outline: Test Likes query
When I construct a REST request with header "x-chenile-tenant-id" and value "<tenantId>"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"name": "ja"
	}
}
"""
Then the http status code is 200
And the top level code is 200
And success is true 
And the REST response key "numRowsReturned" is "1"
And the REST response key "list[0].row.name" is "Vijay"
And the REST response key "list[0].row.id" is "<likeId>"

Examples:
| tenantId | likeId |
| tenant1 | 29 |
| tenant2 | 129 |

Scenario Outline: Test Specific - Test Contains with an array and sort descending
When I construct a REST request with header "x-chenile-tenant-id" and value "<tenantId>"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"branch": [ "Gurgaon", "Jaipur", "Trivandrum"]
	},
	"sortCriteria" :[
		{"name":"branch","ascendingOrder": false}
	]
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "3"
And the REST response key "list[2].row.name" is "Kamala"
And the REST response key "list[0].row.id" is "<containsId1>"
And the REST response key "list[1].row.id" is "<containsId2>"
And the REST response key "list[2].row.id" is "<containsId3>"

Examples:
| tenantId | containsId1 | containsId2 | containsId3 |
| tenant1 | 16 | 21 | 8 |
| tenant2 | 116 | 121 | 108 |

Scenario Outline: Test Specific - Test Two params
When I construct a REST request with header "x-chenile-tenant-id" and value "<tenantId>"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"branch": [ "Bangalore"],
		"name": "ka"
	},
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	]
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "2"
And the REST response key "list[0].row.id" is "<twoParamsId1>"
And the REST response key "list[1].row.id" is "<twoParamsId2>"
And the REST response key "list[0].row.name" is "Akash"
And the REST response key "list[1].row.name" is "Vikas"

Examples:
| tenantId | twoParamsId1 | twoParamsId2 |
| tenant1 | 5 | 18 |
| tenant2 | 105 | 118 |

Scenario Outline: Test Specific - Test Two params but with one of them just as a string
When I construct a REST request with header "x-chenile-tenant-id" and value "<tenantId>"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"branch": "Bangalore",
		"name": "ka"
	},
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	]
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "2"
And the REST response key "list[0].row.id" is "<twoParamsStringId1>"
And the REST response key "list[1].row.id" is "<twoParamsStringId2>"
And the REST response key "list[0].row.name" is "Akash"
And the REST response key "list[1].row.name" is "Vikas"

Examples:
| tenantId | twoParamsStringId1 | twoParamsStringId2 |
| tenant1 | 5 | 18 |
| tenant2 | 105 | 118 |

Scenario: Default tenant when header missing
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"name": "ja"
	}
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "1"
And the REST response key "list[0].row.name" is "Vijay"
And the REST response key "list[0].row.id" is "29"

Scenario: Default tenant when header is empty
When I construct a REST request with header "x-chenile-tenant-id" and value ""
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"name": "ja"
	}
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "1"
And the REST response key "list[0].row.name" is "Vijay"
And the REST response key "list[0].row.id" is "29"

Scenario Outline: Test custom variables bypass filter metadata
When I construct a REST request with header "x-chenile-tenant-id" and value "<tenantId>"
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"branch": [ "Bangalore" ]
	},
	"customVariables" :{
		"minimumId": <minimumId>
	},
	"sortCriteria" :[
		{"name":"name","ascendingOrder": true}
	]
}
"""
Then the http status code is 200
And the top level code is 200
And success is true
And the REST response key "numRowsReturned" is "2"
And the REST response key "list[0].row.name" is "Shankuntala"
And the REST response key "list[1].row.name" is "Vijay"
And the REST response key "list[0].row.id" is "<firstId>"
And the REST response key "list[1].row.id" is "<secondId>"

Examples:
| tenantId | minimumId | firstId | secondId |
| tenant1 | 20 | 26 | 29 |
| tenant2 | 120 | 126 | 129 |

Scenario: Unknown query name returns not found
When I POST a REST request to URL "/q/unknown-query" with payload
"""
{
	"filters" :{
		"name": "ja"
	}
}
"""
Then the http status code is 404
And the top level code is 404
And success is false

Scenario: Sorting on a column that the query does not mark sortable is rejected
When I POST a REST request to URL "/q/students" with payload
"""
{
	"filters" :{
		"name": "ja"
	},
	"sortCriteria" :[
		{"name":"phone","ascendingOrder": true}
	]
}
"""
Then the http status code is 400
And the top level code is 400
And success is false
