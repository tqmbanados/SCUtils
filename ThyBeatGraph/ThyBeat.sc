


ThyBeat {
	classvar <defaultData;
	var <>data = 3;

	*initClass {
		Class.initClassTree(ThyBeatGraph);
		Class.initClassTree(IdentityDictionary);
		defaultData = IdentityDictionary.newFrom([
		dur: 1,
		divs: 2,
		decayTo: 0.2,
		curve: \exp,
		recursionFunc: 2,

	]);

	}

	*new {
		var obj = super.new;


		^obj;
    }

}
